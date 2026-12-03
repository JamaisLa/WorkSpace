package com.workspace.service;

import com.workspace.dto.RoomForm;
import com.workspace.dto.RoomSummary;
import com.workspace.dto.RoomStatistics;
import com.workspace.model.EquipmentStatus;
import com.workspace.model.Equipment;
import com.workspace.model.EquipmentMobility;
import com.workspace.model.Employee;
import com.workspace.model.Reservation;
import com.workspace.model.Room;
import com.workspace.repository.EquipmentRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@Validated
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final EquipmentRepository equipmentRepository;
    private final ReservationNotificationService reservationNotifications;
    private final ReservationService scheduleService;

    public RoomService(RoomRepository roomRepository, ReservationRepository reservationRepository,
                        EquipmentRepository equipmentRepository, ReservationNotificationService reservationNotifications,
                        ReservationService scheduleService) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.equipmentRepository = equipmentRepository;
        this.reservationNotifications = reservationNotifications;
        this.scheduleService = scheduleService;
    }

    public List<RoomSummary> search(String searchQuery, int minimumCapacity) {
        String name = searchQuery == null ? "" : searchQuery.strip();
        return roomRepository
                .findByNameContainingIgnoreCaseAndCapacityGreaterThanEqualOrderByNameAsc(name, Math.max(0, minimumCapacity))
                .stream()
                .map(RoomService::summary)
                .toList();
    }

    public RoomStatistics statistics(LocalDateTime instant) {
        long total = roomRepository.count();
        long occupied = reservationRepository.countOccupiedRooms(instant);
        return new RoomStatistics(total, occupied, total - occupied);
    }

    public RoomSummary view(Long id) {
        return summary(find(id));
    }

    public RoomForm prepareModification(Long id) {
        Room room = find(id);
        RoomForm form = new RoomForm();
        form.setName(room.getName());
        form.setCapacity(room.getCapacity());
        form.setLocation(room.getLocation());
        return form;
    }

    @Transactional
    public Long create(@NotNull @Valid RoomForm form) {
        Room room = new Room(form.getName(), form.getCapacity(), form.getLocation());
        return roomRepository.save(room).getId();
    }

    @Transactional
    public void update(Long id, @NotNull @Valid RoomForm form) {
        Room room = roomRepository.findForReservationById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
        if (form.getCapacity() < room.getCapacity()) {
            boolean insufficient = reservationRepository.findAllByRoomsIdAndEndDateAfter(id, scheduleService.now())
                    .stream().anyMatch(reservation -> reservation.getParticipantCount() > reservation.getRooms().stream()
                            .mapToInt(selected -> selected.getId().equals(id) ? form.getCapacity() : selected.getCapacity())
                            .sum());
            if (insufficient) throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette capacité rendrait insuffisante la capacité totale d’au moins une réservation en cours ou à venir.");
        }
        room.setName(form.getName());
        room.setCapacity(form.getCapacity());
        room.setLocation(form.getLocation());
    }

    @Transactional
    public long delete(Long id) {
        Room room = roomRepository.findForReservationById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
        List<Equipment> equipment = equipmentRepository.findForUpdateByRoomIdOrderById(id);
        if (equipment.stream().anyMatch(RoomService::reassignmentRequired)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Réaffectez les équipements fixes ou en maintenance avant de supprimer cette salle.");
        }
        List<Reservation> reservations = reservationRepository.findAllByRoomIdOrderById(id);
        reservations.forEach(reservation -> {
            reservation.getRooms().remove(room);
            if (reservation.getStartDate().isAfter(scheduleService.now())) {
                Set<Employee> recipients = new LinkedHashSet<>(reservation.getInvitees());
                recipients.add(reservation.getEmployee());
                String message = "La salle « " + room.getName() + " » a été supprimée de la réservation."
                        + (reservation.getRooms().isEmpty() && !reservation.isEquipmentOnlyReservation()
                        ? " La réservation est conservée, mais aucune salle ne lui est associée. Choisissez une nouvelle salle pour la rétablir."
                        : " Les autres salles de la réservation sont conservées.");
                reservationNotifications.notifyUpdate(reservation, recipients, message);
            }
        });
        reservationRepository.flush();
        equipment.forEach(item -> {
            item.setRoom(null);
            item.setStatus(EquipmentStatus.AVAILABLE);
        });
        equipmentRepository.flush();
        roomRepository.delete(room);
        return reservations.size();
    }

    public List<EquipmentToReassign> equipmentToReassign(Long roomId) {
        return equipmentRepository.findAllByRoomId(roomId).stream()
                .filter(RoomService::reassignmentRequired)
                .map(equipment -> new EquipmentToReassign(equipment.getId(), equipment.getName(),
                        equipment.getReference(), equipment.getMobility().getLabel(),
                        equipment.getStatus().getLabel()))
                .toList();
    }

    @Transactional
    public void reassignBeforeDeletion(Long roomId, Long equipmentId, Long destinationId) {
        if (roomId.equals(destinationId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez une autre salle.");
        }
        Room destination = roomRepository.findForReservationById(destinationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle de destination introuvable."));
        Equipment equipment = equipmentRepository.findForReservationById(equipmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Équipement introuvable."));
        if (equipment.getRoom() == null || !roomId.equals(equipment.getRoom().getId())
                || !reassignmentRequired(equipment)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cet équipement ne bloque plus la suppression de cette salle.");
        }

        equipment.setRoom(destination);
        if (equipment.getStatus() != EquipmentStatus.MAINTENANCE) {
            equipment.setStatus(EquipmentStatus.ASSIGNED);
        }
    }

    private static boolean reassignmentRequired(Equipment equipment) {
        return equipment.getMobility() == EquipmentMobility.FIXED
                || equipment.getStatus() == EquipmentStatus.MAINTENANCE;
    }

    public record EquipmentToReassign(Long id, String name, String reference, String mobility, String status) {
    }

    public long reservationCount(Long roomId) {
        return reservationRepository.countByRoomId(roomId);
    }

    public long equipmentCount(Long roomId) {
        return equipmentRepository.countByRoomId(roomId);
    }

    private static RoomSummary summary(Room room) {
        return new RoomSummary(room.getId(), room.getName(), room.getCapacity(), room.getLocation());
    }

    private Room find(Long id) {
        return roomRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
    }
}
