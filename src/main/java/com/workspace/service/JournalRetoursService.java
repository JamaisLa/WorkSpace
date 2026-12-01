package com.workspace.service;

import com.workspace.model.Equipement;
import com.workspace.model.Reservation;
import com.workspace.model.RetourReservation.Statut;
import com.workspace.repository.ReservationRepository;
import com.workspace.service.RetourReservationService.Retour;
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
public class JournalRetoursService {
    private final ReservationRepository reservations;
    private final JdbcTemplate jdbc;

    public JournalRetoursService(ReservationRepository reservations, JdbcTemplate jdbc) {
        this.reservations = reservations;
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void archiver(Reservation reservation) {
        var retour = reservation.getRetour();
        if (retour.isEnAttente()) {
            return;
        }

        Entree entree = entree(reservation);
        jdbc.update("""
                insert into archive_retour_reservation
                    (reservation_id, objet, organisateur, salle, equipements, date_fin,
                     statut, note, commentaire, signalement, date_decision)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, entree.id(), entree.objet(), entree.organisateur(), entree.salle(), entree.equipements(), entree.fin(),
                retour.getStatut().name(), retour.getNote(), retour.getCommentaire(), retour.getSignalement(),
                retour.getDateDecision());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Entree> lister() {
        List<Entree> archive = jdbc.query("""
                select reservation_id, objet, organisateur, salle, equipements, date_fin,
                       statut, note, commentaire, signalement, date_decision
                from archive_retour_reservation
                """, (row, index) -> new Entree(row.getLong("reservation_id"), row.getString("objet"),
                row.getString("organisateur"), row.getString("salle"), row.getString("equipements"),
                row.getObject("date_fin", LocalDateTime.class),
                new Retour(Statut.valueOf(row.getString("statut")).getLibelle(), false,
                        row.getObject("note", Integer.class), row.getString("commentaire"),
                        row.getString("signalement"), row.getObject("date_decision", LocalDateTime.class)), true));
        return Stream.concat(reservations.findAllByOrderByDateFinDescIdDesc().stream().map(this::entree), archive.stream())
                .sorted(Comparator.comparing(Entree::fin).thenComparing(Entree::id).reversed())
                .toList();
    }

    private Entree entree(Reservation reservation) {
        return new Entree(reservation.getId(), reservation.getObjet(),
                reservation.getEmploye().getPrenom() + " " + reservation.getEmploye().getNom(),
                reservation.getSalle() == null ? "Équipement seul" : reservation.getSalle().getNom(),
                reservation.getEquipements().stream().map(Equipement::getNom).sorted().collect(Collectors.joining(", ")),
                reservation.getDateFin(), Retour.de(reservation.getRetour()), false);
    }

    public record Entree(Long id, String objet, String organisateur, String salle, String equipements,
                         LocalDateTime fin, Retour retour, boolean archivee) {
    }
}
