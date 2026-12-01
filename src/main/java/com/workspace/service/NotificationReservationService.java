package com.workspace.service;

import com.workspace.model.Employe;
import com.workspace.model.NotificationReservation;
import com.workspace.model.Reservation;
import com.workspace.repository.NotificationReservationRepository;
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
public class NotificationReservationService {
    private final NotificationReservationRepository notifications;
    private final ZoneId zoneId;

    public NotificationReservationService(NotificationReservationRepository notifications,
                                          @Value("${workspace.time-zone:Europe/Paris}") String fuseauHoraire) {
        this.notifications = notifications;
        this.zoneId = ZoneId.of(fuseauHoraire);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifierInvites(Reservation reservation) {
        Employe organisateur = reservation.getEmploye();
        String message = organisateur.getPrenom() + " " + organisateur.getNom()
                + " a annulé la réunion.";
        enregistrer(reservation, reservation.getInvites(), message, false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifierSuppressionRessource(Reservation reservation, String message) {
        if (!reservation.getDateDebut().isAfter(LocalDateTime.now(zoneId))) {
            return;
        }
        Set<Employe> destinataires = new LinkedHashSet<>(reservation.getInvites());
        destinataires.add(reservation.getEmploye());
        enregistrer(reservation, destinataires, message, false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifierModification(Reservation reservation, Set<Employe> destinataires, String message) {
        enregistrer(reservation, destinataires, message, true);
    }

    public List<NotificationReservation> lister(String identifiant) {
        return notifications.findAllByDestinataire_IdentifiantConnexionIgnoreCaseOrderByIdDesc(identifiant);
    }

    public boolean existeNonLue(String identifiant) {
        return notifications.existsByDestinataire_IdentifiantConnexionIgnoreCaseAndLueFalse(identifiant);
    }

    @Transactional
    public void marquerLue(Long id, String identifiant) {
        notifications.findByIdAndDestinataire_IdentifiantConnexionIgnoreCase(id, identifiant)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                .marquerLue();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void marquerToutesLues(String identifiant) {
        notifications.marquerToutesLues(identifiant);
    }

    private void enregistrer(Reservation reservation, Set<Employe> destinataires, String message,
                             boolean modification) {
        notifications.saveAll(destinataires.stream()
                .map(destinataire -> new NotificationReservation(destinataire, reservation.getObjet(),
                        message, reservation.getDateDebut(), modification))
                .toList());
    }
}
