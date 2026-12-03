package com.workspace.service;

import com.workspace.dto.ReservationSummary;
import com.workspace.model.Employee;
import com.workspace.model.Reservation;
import com.workspace.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InvitationService {
    private final ReservationRepository reservations;

    private final ReservationService reservationService;

    private final ReservationNotificationService reservationTracking;

    public InvitationService(ReservationRepository reservations, ReservationService reservationService,
                             ReservationNotificationService reservationTracking) {
        this.reservations = reservations;
        this.reservationService = reservationService;
        this.reservationTracking = reservationTracking;
    }

    public boolean hasUnread(String recipient) {
        return reservations.existsInvitationUnread(recipient);
    }

    public List<Notification> notifications(String recipient) {
        return reservations.findAllByInviteesLoginIdentifierIgnoreCaseOrderByStartDateDesc(recipient)
                .stream()
                .map(reservation -> new Notification(reservation.getId(), reservation.getSubject(),
                reservation.getRooms().isEmpty() && !reservation.isEquipmentOnlyReservation()
                        ? "Salle supprimée — à réattribuer" : reservation.getRooms().stream()
                        .map(com.workspace.model.Room::getName).sorted()
                        .collect(java.util.stream.Collectors.joining(", ")), fullName(reservation.getEmployee()),
                        reservation.getStartDate(), reservation.getEndDate(),
                        reservation.getReadInvitations().stream().noneMatch(employee ->
                                employee.getLoginIdentifier().equalsIgnoreCase(recipient))))
                .toList();
    }

    public InvitedReservation view(Long id, String recipient) {
        Reservation reservation = reservations.findByIdAndInviteesLoginIdentifierIgnoreCase(id, recipient)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new InvitedReservation(reservationService.summary(reservation), fullName(reservation.getEmployee()));
    }

    @Transactional
    public void markAsRead(Long id, String recipient) {
        Reservation reservation = reservations.findForUpdateByIdAndInviteesLoginIdentifierIgnoreCase(id, recipient)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        markInvitationAsRead(reservation, recipient);
    }

    @Transactional
    public void markAllAsRead(String recipient) {
        reservations.findInvitationsUnreadForUpdate(recipient)
                .forEach(reservation -> markInvitationAsRead(reservation, recipient));
        reservationTracking.markAllAsRead(recipient);
    }

    private void markInvitationAsRead(Reservation reservation, String recipient) {
        Employee invitee = reservation.getInvitees().stream()
                .filter(employee -> employee.getLoginIdentifier().equalsIgnoreCase(recipient))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        reservation.getReadInvitations().add(invitee);
    }

    private static String fullName(Employee employee) {
        return employee.getFirstName() + " " + employee.getName();
    }

    public record Notification(Long id, String subject, String room, String organizer, LocalDateTime start,
                               LocalDateTime end, boolean unread) {
    }

    public record InvitedReservation(ReservationSummary reservation, String organizer) {
    }
}
