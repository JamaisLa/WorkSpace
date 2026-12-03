package com.workspace.service;

import com.workspace.dto.ReservationForm;
import com.workspace.dto.EquipmentReservationForm;
import com.workspace.dto.ReservationSummary;
import com.workspace.dto.HourlyAvailability;
import com.workspace.dto.RoomAvailability;
import com.workspace.model.Employee;
import com.workspace.model.EmployeeRole;
import com.workspace.model.Equipment;
import com.workspace.model.EquipmentStatus;
import com.workspace.model.EquipmentMobility;
import com.workspace.model.Reservation;
import com.workspace.model.Room;
import com.workspace.repository.EmployeeRepository;
import com.workspace.repository.EquipmentRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.RoomRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;

@Service
@Validated
@Transactional(readOnly = true)
public class ReservationService {
    private static final DateTimeFormatter DATE_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORM_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final EmployeeRepository employeeRepository;
    private final EquipmentRepository equipmentRepository;
    private final ZoneId zoneId;
    private final ReservationNotificationService reservationNotifications;
    private final FeedbackJournalService feedbackJournal;

    public ReservationService(ReservationRepository reservationRepository,
                              RoomRepository roomRepository,
                              EmployeeRepository employeeRepository,
                              EquipmentRepository equipmentRepository,
                              ReservationNotificationService reservationNotifications,
                              FeedbackJournalService feedbackJournal,
                              @Value("${workspace.time-zone:Europe/Paris}") String timeZone) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.employeeRepository = employeeRepository;
        this.equipmentRepository = equipmentRepository;
        this.reservationNotifications = reservationNotifications;
        this.feedbackJournal = feedbackJournal;
        this.zoneId = ZoneId.of(timeZone);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(zoneId).truncatedTo(ChronoUnit.MINUTES);
    }

    public LocalDate today() {
        return LocalDate.now(zoneId);
    }

    public List<RoomAvailability> availabilities(LocalDate date) {
        return availabilities(date, null);
    }

    public List<RoomAvailability> availabilities(LocalDate date, Long ignoredReservationId) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
        Map<Long, List<Reservation>> reservationsByRoom = reservationRepository
                .findAllByStartDateLessThanAndEndDateGreaterThanOrderByStartDateAsc(endOfDay, startOfDay)
                .stream()
                .filter(reservation -> !reservation.getRooms().isEmpty())
                .filter(reservation -> !reservation.getId().equals(ignoredReservationId))
                .flatMap(reservation -> reservation.getRooms().stream().map(room -> Map.entry(room.getId(), reservation)))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        return roomRepository.findByNameContainingIgnoreCaseAndCapacityGreaterThanEqualOrderByNameAsc("", 0)
                .stream()
                .map(room -> new RoomAvailability(room.getId(), room.getName(), room.getCapacity(),
                        buildHours(date, reservationsByRoom.getOrDefault(room.getId(), List.of()))))
                .toList();
    }

    public List<AvailableParticipant> availableParticipants(String employeeIdentifier) {
        Employee organizer = employeeRepository.findByLoginIdentifierIgnoreCase(employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        return employeeRepository.findAllByIdNotOrderByNameAscFirstNameAsc(organizer.getId()).stream()
                .filter(participant -> canInvite(organizer, participant))
                .map(participant -> new AvailableParticipant(participant.getId(), participant.getFirstName(),
                        participant.getName()))
                .toList();
    }

    public record AvailableParticipant(Long id, String firstName, String name) {
    }

    private Set<Employee> validateParticipants(ReservationForm form, Employee organizer) {
        Set<Long> ids = form.getParticipantIds();
        if (ids.size() > form.getParticipantCount()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le nombre de participants ne peut pas être inférieur au nombre d’invités.");
        }
        List<Employee> participants = employeeRepository.findAllById(ids);
        if (participants.size() != ids.size() || participants.stream().anyMatch(participant ->
                participant.getId().equals(organizer.getId()) || !canInvite(organizer, participant))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un des comptes sélectionnés ne peut pas être invité.");
        }
        return Set.copyOf(participants);
    }

    private boolean canInvite(Employee organizer, Employee participant) {
        return organizer.getRole() == EmployeeRole.ADMIN || participant.getRole() == EmployeeRole.EMPLOYEE;
    }

    public List<Equipment> bookableEquipment() {
        return equipmentRepository.findAllByMobilityAndStatusNotOrderByNameAsc(
                EquipmentMobility.MOBILE, EquipmentStatus.MAINTENANCE);
    }

    public Set<Long> unavailableEquipmentIds(LocalDateTime startDate, LocalDateTime endDate, Long ignoredReservationId) {
        if (startDate == null || endDate == null || !endDate.isAfter(startDate)) return Set.of();
        return bookableEquipment().stream()
                .filter(item -> ignoredReservationId == null
                        ? reservationRepository.existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThan(
                                item.getId(), endDate, startDate)
                        : reservationRepository.existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
                                item.getId(), endDate, startDate, ignoredReservationId))
                .map(Equipment::getId)
                .collect(Collectors.toSet());
    }

    public List<ReservationSummary> myReservations(String employeeIdentifier) {
        return myReservationsOfType(employeeIdentifier, false);
    }

    public List<ReservationSummary> myEquipmentReservations(String employeeIdentifier) {
        return myReservationsOfType(employeeIdentifier, true);
    }

    private List<ReservationSummary> myReservationsOfType(String employeeIdentifier, boolean equipmentOnly) {
        Employee employee = employeeRepository.findByLoginIdentifierIgnoreCase(employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        return reservationRepository.findAllByEmployeeIdOrderByStartDateDesc(employee.getId()).stream()
                .map(this::summary)
                .filter(reservation -> reservation.equipmentOnlyReservation() == equipmentOnly)
                .toList();
    }

    public ReservationSummary view(Long id, String employeeIdentifier) {
        return summary(findReservation(id, employeeIdentifier));
    }

    public ReservationForm prepareModification(Long id, String employeeIdentifier) {
        Reservation reservation = findReservation(id, employeeIdentifier);
        validateModificationAllowed(reservation);
        ReservationForm form = new ReservationForm();
        form.setRoomIds(reservation.getRooms().stream().map(Room::getId).collect(Collectors.toSet()));
        form.setSubject(reservation.getSubject());
        form.setStartDate(reservation.getStartDate());
        form.setEndDate(reservation.getEndDate());
        form.setParticipantCount(reservation.getParticipantCount());
        form.setEquipmentIds(reservation.getEquipment().stream()
                .map(Equipment::getId)
                .collect(Collectors.toSet()));
        form.setParticipantIds(reservation.getInvitees().stream().map(Employee::getId).collect(Collectors.toSet()));
        return form;
    }

    @Transactional
    public void update(Long id, @NotNull @Valid ReservationForm form, @NotNull String employeeIdentifier) {
        Reservation reservation = findReservation(id, employeeIdentifier);
        validateModificationAllowed(reservation);
        Set<Room> rooms = validateRooms(form.getRoomIds(), form, id);
        Set<Equipment> equipment = validateEquipment(form, id);

        Set<Employee> invitees = validateParticipants(form, reservation.getEmployee());
        Set<Employee> preservedInvitees = new LinkedHashSet<>(reservation.getInvitees());
        preservedInvitees.retainAll(invitees);
        List<String> changes = describeChanges(reservation, rooms, form);

        reservation.getReadInvitations().retainAll(invitees);
        reservation.getInvitees().retainAll(invitees);
        reservation.getInvitees().addAll(invitees);
        reservation.setRooms(rooms);
        reservation.setStartDate(form.getStartDate());
        reservation.setEndDate(form.getEndDate());
        reservation.setSubject(form.getSubject());
        reservation.setParticipantCount(form.getParticipantCount());
        reservation.setEquipment(equipment);
        if (!preservedInvitees.isEmpty() && !changes.isEmpty()) {
            reservationNotifications.notifyUpdate(reservation, preservedInvitees,
                    "La réunion a été modifiée. " + String.join(" ", changes));
        }
    }

    private List<String> describeChanges(Reservation reservation, Set<Room> rooms, ReservationForm form) {
        List<String> changes = new ArrayList<>();
        if (!reservation.getStartDate().equals(form.getStartDate())
                || !reservation.getEndDate().equals(form.getEndDate())) {
            changes.add("Nouveau créneau du " + DATE_DISPLAY_FORMAT.format(form.getStartDate())
                    + " au " + DATE_DISPLAY_FORMAT.format(form.getEndDate()) + ".");
        }
        Set<Long> oldRoomIds = reservation.getRooms().stream().map(Room::getId).collect(Collectors.toSet());
        Set<Long> newRoomIds = rooms.stream().map(Room::getId).collect(Collectors.toSet());
        if (!oldRoomIds.equals(newRoomIds)) {
            changes.add("Nouvelles salles : " + rooms.stream().map(Room::getName).sorted().collect(Collectors.joining(", ")) + ".");
        }
        if (!reservation.getSubject().equals(form.getSubject())) {
            changes.add("Nouveau motif « " + form.getSubject() + " ».");
        }
        return changes;
    }

    @Transactional
    public void cancel(Long id, String employeeIdentifier) {
        Reservation reservation = reservationRepository
                .findForUpdateByIdAndEmployeeLoginIdentifierIgnoreCase(id, employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (!reservation.getEndDate().isAfter(now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une réservation terminée doit être supprimée depuis l’historique.");
        }
        reservationNotifications.notifyInvitees(reservation);
        reservationRepository.delete(reservation);
    }

    @Transactional
    public void deleteHistory(Long id, String employeeIdentifier) {
        Reservation reservation = reservationRepository
                .findForUpdateByIdAndEmployeeLoginIdentifierIgnoreCase(id, employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getEndDate().isAfter(now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seules les réservations terminées peuvent être supprimées de l’historique.");
        }
        feedbackJournal.archive(reservation);
        reservationRepository.delete(reservation);
    }

    private Reservation findReservation(Long id, String employeeIdentifier) {
        return reservationRepository.findByIdAndEmployeeLoginIdentifierIgnoreCase(id, employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
    }

    @Transactional
    public Long create(@NotNull @Valid ReservationForm form, @NotNull String employeeIdentifier) {
        Set<Room> rooms = validateRooms(form.getRoomIds(), form, null);
        Employee employee = employeeRepository.findByLoginIdentifierIgnoreCase(employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));

        Set<Equipment> equipment = validateEquipment(form, null);

        Reservation reservation = new Reservation(rooms.stream().findFirst().orElseThrow(), employee, form.getStartDate(), form.getEndDate(),
                form.getSubject(), form.getParticipantCount(), equipment);
        reservation.setRooms(rooms);
        reservation.getInvitees().addAll(validateParticipants(form, employee));
        return reservationRepository.save(reservation).getId();
    }

    @Transactional
    public Long createEquipmentReservation(@NotNull @Valid EquipmentReservationForm form,
                                             @NotNull String employeeIdentifier) {
        validatePeriod(form.getStartDate(), form.getEndDate());
        Employee employee = employeeRepository.findByLoginIdentifierIgnoreCase(employeeIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        Set<Equipment> equipment = validateEquipment(form.getEquipmentIds(), form.getStartDate(),
                form.getEndDate(), null);
        Reservation reservation = new Reservation(null, employee, form.getStartDate(), form.getEndDate(),
                form.getSubject(), 1, equipment);
        return reservationRepository.save(reservation).getId();
    }

    private void validateModificationAllowed(Reservation reservation) {
        if (reservation.isEquipmentOnlyReservation()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Les réservations d’équipement seul ne peuvent pas être modifiées ici.");
        }
        if (!reservation.getStartDate().isAfter(now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une réservation commencée ou passée ne peut plus être modifiée.");
        }
    }

    private Set<Room> validateRooms(Set<Long> ids, ReservationForm form, Long reservationId) {
        validatePeriod(form.getStartDate(), form.getEndDate());
        if (ids == null || ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Choisissez au moins une salle.");
        }
        Set<Room> rooms = new LinkedHashSet<>();
        for (Long id : ids.stream().sorted().toList()) {
            Room room = roomRepository.findForReservationById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable."));
            boolean occupied = reservationId == null
                    ? reservationRepository.existsByRoomIdAndStartDateLessThanAndEndDateGreaterThan(
                            id, form.getEndDate(), form.getStartDate())
                    : reservationRepository.existsByRoomIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
                            id, form.getEndDate(), form.getStartDate(), reservationId);
            if (occupied) throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une des salles choisies est déjà réservée sur ce créneau.");
            rooms.add(room);
        }
        if (rooms.stream().mapToInt(Room::getCapacity).sum() < form.getParticipantCount())
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La capacité totale des salles choisies est insuffisante pour les participants.");
        return rooms;
    }

    private void validatePeriod(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate.isBefore(now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La date et l’heure de début doivent être dans le futur.");
        }
        if (!endDate.isAfter(startDate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La fin de la réservation doit être après son début.");
        }
    }

    private Set<Equipment> validateEquipment(ReservationForm form, Long reservationId) {
        return validateEquipment(form.getEquipmentIds(), form.getStartDate(), form.getEndDate(), reservationId);
    }

    private Set<Equipment> validateEquipment(Set<Long> ids, LocalDateTime startDate,
                                                LocalDateTime endDate, Long reservationId) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }

        Set<Equipment> equipmentItems = new LinkedHashSet<>();

        // Lock equipment in ascending ID order for requests that include multiple items.
        for (Long id : ids.stream().sorted().toList()) {
            Equipment equipment = equipmentRepository.findForReservationById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Un équipement sélectionné est introuvable."));
            if (equipment.getMobility() != EquipmentMobility.MOBILE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seuls les équipements mobiles peuvent être réservés.");
            }
            if (equipment.getStatus() == EquipmentStatus.MAINTENANCE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un équipement en maintenance ne peut pas être réservé.");
            }
            boolean occupiedEquipment = reservationId == null
                    ? reservationRepository.existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThan(
                            equipment.getId(), endDate, startDate)
                    : reservationRepository.existsByEquipmentIdAndStartDateLessThanAndEndDateGreaterThanAndIdNot(
                            equipment.getId(), endDate, startDate, reservationId);
            if (occupiedEquipment) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un équipement sélectionné est déjà réservé sur ce créneau.");
            }
            equipmentItems.add(equipment);
        }
        return equipmentItems;
    }

    ReservationSummary summary(Reservation reservation) {
        boolean equipmentOnly = reservation.isEquipmentOnlyReservation();
        List<String> equipmentNames = reservation.getEquipment().stream()
                .map(Equipment::getName)
                .sorted()
                .toList();
        return new ReservationSummary(reservation.getId(), reservation.getSubject(),
                DATE_DISPLAY_FORMAT.format(reservation.getStartDate()), DATE_DISPLAY_FORMAT.format(reservation.getEndDate()),
                equipmentOnly ? "Sans salle (équipement seul)" : reservation.getRooms().isEmpty()
                        ? "Salle supprimée — à réattribuer" : reservation.getRooms().stream()
                        .map(Room::getName).sorted().collect(Collectors.joining(", ")),
                equipmentOnly ? null : reservation.getParticipantCount(), equipmentNames,
                !equipmentOnly && reservation.getStartDate().isAfter(now()),
                !reservation.getEndDate().isAfter(now()), equipmentOnly);
    }

    private List<HourlyAvailability> buildHours(LocalDate date, List<Reservation> reservations) {
        LocalDateTime now = now();
        int firstHour = date.isEqual(now.toLocalDate())
                ? now.getHour() + (now.getMinute() == 0 ? 0 : 1)
                : 0;
        return java.util.stream.IntStream.range(firstHour, 24)
                .mapToObj(hour -> {
                    LocalDateTime start = date.atTime(hour, 0);
                    LocalDateTime end = start.plusHours(1);
                    List<Reservation> conflicts = reservations.stream()
                            .filter(reservation -> reservation.getStartDate().isBefore(end)
                                    && reservation.getEndDate().isAfter(start))
                            .toList();
                    boolean reserved = !conflicts.isEmpty();
                    String description = conflicts.stream()
                            .map(reservation -> "Réservée de " + formatInterval(reservation, date))
                            .collect(Collectors.joining(" ; "));
                    String timeSlot = conflicts.stream()
                            .filter(reservation -> !reservation.getStartDate().isBefore(start))
                            .map(reservation -> formatInterval(reservation, date))
                            .collect(Collectors.joining(" · "));
                    if (timeSlot.isEmpty() && hour == 0 && conflicts.stream()
                            .anyMatch(reservation -> reservation.getStartDate().isBefore(start))) {
                        timeSlot = "En cours";
                    }
                    return new HourlyAvailability(TIME_DISPLAY_FORMAT.format(start),
                            DATE_TIME_FORM_FORMAT.format(start), !reserved,
                            reserved, timeSlot, description);
                })
                .toList();
    }

    private static String formatInterval(Reservation reservation, LocalDate date) {
        LocalDateTime start = reservation.getStartDate();
        LocalDateTime end = reservation.getEndDate();
        if (start.toLocalDate().equals(date) && end.toLocalDate().equals(date)) {
            return TIME_DISPLAY_FORMAT.format(start) + "–" + TIME_DISPLAY_FORMAT.format(end);
        }
        return DATE_DISPLAY_FORMAT.format(start) + "–" + DATE_DISPLAY_FORMAT.format(end);
    }
}
