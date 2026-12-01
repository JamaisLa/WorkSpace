package com.workspace.service;

import com.workspace.model.Reservation;
import com.workspace.model.RetourReservation;
import com.workspace.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class RetourReservationService {
    private final ReservationRepository reservations;
    private final ReservationService horaire;

    public RetourReservationService(ReservationRepository reservations, ReservationService horaire) {
        this.reservations = reservations;
        this.horaire = horaire;
    }

    public Retour consulter(Long id, String organisateur) {
        Reservation reservation = reservations.findByIdAndEmploye_IdentifiantConnexionIgnoreCase(id, organisateur)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        return Retour.de(reservation.getRetour());
    }

    @Transactional
    public void soumettre(Long id, String organisateur, Integer note, String commentaire, String signalement) {
        if (note == null || note < 1 || note > 5
                || commentaire.length() > 2000 || signalement.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choisissez une note de 1 à 5 et limitez chaque texte à 2 000 caractères.");
        }
        LocalDateTime maintenant = horaire.maintenant();
        retourAModifier(id, organisateur, maintenant)
                .soumettre(note, commentaire.strip(), signalement.strip(), maintenant);
    }

    @Transactional
    public void ignorer(Long id, String organisateur) {
        LocalDateTime maintenant = horaire.maintenant();
        retourAModifier(id, organisateur, maintenant).ignorer(maintenant);
    }

    private RetourReservation retourAModifier(Long id, String organisateur, LocalDateTime maintenant) {
        Reservation reservation = reservations.findForUpdateByIdAndEmploye_IdentifiantConnexionIgnoreCase(id, organisateur)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getDateFin().isAfter(maintenant)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La réservation est encore à venir ou en cours.");
        }
        RetourReservation retour = reservation.getRetour();
        if (!retour.isEnAttente()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le retour a déjà été enregistré.");
        }
        return retour;
    }

    public record Retour(String statut, boolean enAttente, Integer note, String commentaire, String signalement,
                         LocalDateTime dateDecision) {
        static Retour de(RetourReservation retour) {
            return new Retour(retour.getStatut().getLibelle(), retour.isEnAttente(), retour.getNote(),
                    retour.getCommentaire(), retour.getSignalement(), retour.getDateDecision());
        }
    }
}
