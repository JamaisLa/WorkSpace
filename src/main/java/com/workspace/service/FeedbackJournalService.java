package com.workspace.service;

import com.workspace.model.Equipment;
import com.workspace.model.Reservation;
import com.workspace.model.ReservationFeedback.Status;
import com.workspace.model.ReservationFeedbackStatusConverter;
import com.workspace.repository.ReservationRepository;
import com.workspace.service.ReservationFeedbackService.Feedback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class FeedbackJournalService {
    private final ReservationRepository reservations;
    private final JdbcTemplate jdbc;

    public FeedbackJournalService(ReservationRepository reservations, JdbcTemplate jdbc) {
        this.reservations = reservations;
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archive(Reservation reservation) {
        var feedback = reservation.getFeedback();
        if (feedback.isPending()) {
            return;
        }

        Entry entry = entry(reservation);
        jdbc.update("""
                insert into archive_retour_reservation
                    (reservation_id, objet, organisateur, salle, equipements, date_fin,
                     statut, note, commentaire, signalement, date_decision)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, entry.id(), entry.subject(), entry.organizer(), entry.room(), entry.equipment(), entry.end(),
                new ReservationFeedbackStatusConverter().convertToDatabaseColumn(feedback.getStatus()),
                feedback.getRating(), feedback.getComment(), feedback.getIssueReport(),
                feedback.getDecisionDate());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Entry> list() {
        List<Entry> archive = jdbc.query("""
                select reservation_id, objet, organisateur, salle, equipements, date_fin,
                       statut, note, commentaire, signalement, date_decision
                from archive_retour_reservation
                """, (row, index) -> new Entry(row.getLong("reservation_id"), row.getString("objet"),
                row.getString("organisateur"), row.getString("salle"), row.getString("equipements"),
                row.getObject("date_fin", LocalDateTime.class),
                new Feedback(new ReservationFeedbackStatusConverter()
                        .convertToEntityAttribute(row.getString("statut")).getLabel(), false,
                        row.getObject("note", Integer.class), row.getString("commentaire"),
                        row.getString("signalement"), row.getObject("date_decision", LocalDateTime.class)), true));
        return Stream.concat(reservations.findAllByOrderByEndDateDescIdDesc().stream().map(this::entry), archive.stream())
                .sorted(Comparator.comparing(Entry::end).thenComparing(Entry::id).reversed())
                .toList();
    }

    private Entry entry(Reservation reservation) {
        return new Entry(reservation.getId(), reservation.getSubject(),
                reservation.getEmployee().getFirstName() + " " + reservation.getEmployee().getName(),
                reservation.isEquipmentOnlyReservation() ? "Équipement seul" : reservation.getRooms().isEmpty()
                        ? "Salle supprimée — à réattribuer" : reservation.getRooms().stream()
                        .map(com.workspace.model.Room::getName).sorted().collect(java.util.stream.Collectors.joining(", ")),
                reservation.getEquipment().stream().map(Equipment::getName).sorted().collect(Collectors.joining(", ")),
                reservation.getEndDate(), Feedback.de(reservation.getFeedback()), false);
    }

    public record Entry(Long id, String subject, String organizer, String room, String equipment,
                         LocalDateTime end, Feedback feedback, boolean archived) {
    }
}
