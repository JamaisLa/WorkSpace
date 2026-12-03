package com.workspace.service;

import com.workspace.model.Employee;
import com.workspace.model.ReservationNotification;
import com.workspace.model.Reservation;
import com.workspace.repository.ReservationNotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ReservationNotificationService {
    private final ReservationNotificationRepository notifications;
    private final ZoneId zoneId;

    public ReservationNotificationService(ReservationNotificationRepository notifications,
                                          @Value("${workspace.time-zone:Europe/Paris}") String timeZone) {
        this.notifications = notifications;
        this.zoneId = ZoneId.of(timeZone);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyInvitees(Reservation reservation) {
        Employee organizer = reservation.getEmployee();
        String message = organizer.getFirstName() + " " + organizer.getName()
                + " a annulé la réunion.";
        save(reservation, reservation.getInvitees(), message, false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyResourceDeletion(Reservation reservation, String message) {
        if (!reservation.getStartDate().isAfter(LocalDateTime.now(zoneId))) {
            return;
        }
        Set<Employee> recipients = new LinkedHashSet<>(reservation.getInvitees());
        recipients.add(reservation.getEmployee());
        save(reservation, recipients, message, false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyUpdate(Reservation reservation, Set<Employee> recipients, String message) {
        save(reservation, recipients, message, true);
    }

    public List<ReservationNotification> list(String identifier) {
        return notifications.findAllByRecipientLoginIdentifierIgnoreCaseOrderByIdDesc(identifier);
    }

    public boolean hasUnread(String identifier) {
        return notifications.existsByRecipientLoginIdentifierIgnoreCaseAndReadFalse(identifier);
    }

    @Transactional
    public void markAsRead(Long id, String identifier) {
        notifications.findByIdAndRecipientLoginIdentifierIgnoreCase(id, identifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                .markAsRead();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markAllAsRead(String identifier) {
        notifications.markAllAsRead(identifier);
    }

    private void save(Reservation reservation, Set<Employee> recipients, String message,
                             boolean update) {
        notifications.saveAll(recipients.stream()
                .map(recipient -> new ReservationNotification(recipient, reservation.getSubject(),
                        message, reservation.getStartDate(), update))
                .toList());
    }
}
