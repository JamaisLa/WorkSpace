package com.workspace.service;

import com.workspace.dto.AssignmentForm;
import com.workspace.dto.EquipmentForm;
import com.workspace.dto.EquipmentSummary;
import com.workspace.model.Equipment;
import com.workspace.model.EquipmentStatus;
import com.workspace.model.EquipmentMobility;
import com.workspace.model.Reservation;
import com.workspace.model.Room;
import com.workspace.model.EquipmentType;
import com.workspace.repository.EquipmentRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.RoomRepository;
import com.workspace.repository.EquipmentTypeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Validated
@Transactional(readOnly = true)
public class EquipmentService {
    private final EquipmentRepository equipmentRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationNotificationService reservationNotifications;
    private final FeedbackJournalService feedbackJournal;

    public EquipmentService(EquipmentRepository equipmentRepository,
                             EquipmentTypeRepository equipmentTypeRepository,
                             RoomRepository roomRepository, ReservationRepository reservationRepository,
                             ReservationNotificationService reservationNotifications,
                             FeedbackJournalService feedbackJournal) {
        this.equipmentRepository = equipmentRepository;
        this.equipmentTypeRepository = equipmentTypeRepository;
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.reservationNotifications = reservationNotifications;
        this.feedbackJournal = feedbackJournal;
    }

    public List<EquipmentSummary> search(String searchQuery, EquipmentStatus status) {
        String term = searchQuery == null ? "" : searchQuery.strip();
        return equipmentRepository.search(term, status).stream()
                .map(EquipmentService::summary)
                .toList();
    }

    public EquipmentSummary view(Long id) {
        return summary(find(id));
    }

    public EquipmentForm prepareModification(Long id) {
        Equipment equipment = find(id);
        EquipmentForm form = new EquipmentForm();
        form.setName(equipment.getName());
        form.setReference(equipment.getReference());
        form.setEquipmentTypeId(equipment.getEquipmentType().getId());
        form.setMobility(equipment.getMobility());
        form.setRoomId(equipment.getRoom() == null ? null : equipment.getRoom().getId());
        return form;
    }

    @Transactional
    public Long create(@NotNull @Valid EquipmentForm form) {
        validateReferenceAvailable(form.getReference(), null);
        EquipmentType type = findType(form.getEquipmentTypeId());
        Room room = findRoomOptional(form.getRoomId());
        Equipment equipment = new Equipment(form.getName(), form.getReference(),
                form.getMobility(), type, room);
        equipment.setStatus(room == null ? EquipmentStatus.AVAILABLE : EquipmentStatus.ASSIGNED);
        return equipmentRepository.save(equipment).getId();
    }

    @Transactional
    public void update(Long id, @NotNull @Valid EquipmentForm form) {
        Equipment equipment = find(id);
        validateReferenceAvailable(form.getReference(), id);
        EquipmentType type = findType(form.getEquipmentTypeId());
        Room room = findRoomOptional(form.getRoomId());

        boolean locationChanged = !sameRoom(equipment.getRoom(), room)
                || equipment.getMobility() != form.getMobility();
        if (equipment.getStatus() == EquipmentStatus.MAINTENANCE && locationChanged) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un équipement en maintenance conserve son emplacement jusqu’à sa remise en service.");
        }

        equipment.setName(form.getName());
        equipment.setReference(form.getReference());
        equipment.setEquipmentType(type);
        if (equipment.getStatus() != EquipmentStatus.MAINTENANCE) {
            equipment.setMobility(form.getMobility());
            equipment.setRoom(room);
            equipment.setStatus(room == null ? EquipmentStatus.AVAILABLE : EquipmentStatus.ASSIGNED);
        }
    }

    @Transactional
    public void assign(Long id, @NotNull @Valid AssignmentForm form) {
        Equipment equipment = find(id);
        if (equipment.getStatus() == EquipmentStatus.MAINTENANCE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Remettez l’équipement en service avant de l’affecter.");
        }
        equipment.setRoom(findRoom(form.getRoomId()));
        equipment.setStatus(EquipmentStatus.ASSIGNED);
    }

    @Transactional
    public void remove(Long id) {
        Equipment equipment = find(id);
        if (equipment.getMobility() == EquipmentMobility.FIXED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un équipement fixe doit rester rattaché à sa salle.");
        }
        if (equipment.getStatus() == EquipmentStatus.MAINTENANCE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un équipement en maintenance conserve son emplacement.");
        }
        equipment.setRoom(null);
        equipment.setStatus(EquipmentStatus.AVAILABLE);
    }

    @Transactional
    public void setUnderMaintenance(Long id) {
        find(id).setStatus(EquipmentStatus.MAINTENANCE);
    }

    @Transactional
    public void restoreToService(Long id) {
        Equipment equipment = find(id);
        equipment.setStatus(equipment.getRoom() == null
                ? EquipmentStatus.AVAILABLE : EquipmentStatus.ASSIGNED);
    }

    @Transactional
    public void delete(Long id) {
        Equipment equipment = equipmentRepository.findForReservationById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Équipement introuvable"));
        List<Reservation> reservations = reservationRepository.findForUpdateByEquipment(equipment);
        String message = "Un administrateur a supprimé l’équipement « " + equipment.getName()
                + " » (" + equipment.getReference() + "). La réservation a été annulée.";
        reservations.forEach(reservation -> {
            feedbackJournal.archive(reservation);
            reservationNotifications.notifyResourceDeletion(reservation, message);
        });
        reservationRepository.deleteAll(reservations);
        reservationRepository.flush();
        equipmentRepository.delete(equipment);
    }

    public long reservationCount(Long id) {
        return reservationRepository.countByEquipmentId(id);
    }

    private void validateReferenceAvailable(String reference, Long id) {
        boolean alreadyUsed = id == null
                ? equipmentRepository.existsByReferenceIgnoreCase(reference)
                : equipmentRepository.existsByReferenceIgnoreCaseAndIdNot(reference, id);
        if (alreadyUsed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette référence est déjà utilisée par un autre équipement.");
        }
    }

    private EquipmentType findType(Long id) {
        return equipmentTypeRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Type d’équipement introuvable"));
    }

    private Room findRoomOptional(Long id) {
        return id == null ? null : findRoom(id);
    }

    private Room findRoom(Long id) {
        return roomRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Salle introuvable"));
    }

    private Equipment find(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Équipement introuvable"));
    }

    private static boolean sameRoom(Room first, Room deuxieme) {
        return first == null ? deuxieme == null
                : deuxieme != null && first.getId().equals(deuxieme.getId());
    }

    private static EquipmentSummary summary(Equipment equipment) {
        Room room = equipment.getRoom();
        return new EquipmentSummary(equipment.getId(), equipment.getName(), equipment.getReference(),
                equipment.getStatus(), equipment.getMobility(), equipment.getEquipmentType().getId(),
                equipment.getEquipmentType().getName(), room == null ? null : room.getId(),
                room == null ? null : room.getName());
    }
}
