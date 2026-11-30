package com.workspace.service;

import com.workspace.dto.ReservationResume;
import com.workspace.model.Employe;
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

    private final NotificationReservationService suiviReservations;

    public InvitationService(ReservationRepository reservations, ReservationService reservationService,
                             NotificationReservationService suiviReservations) {
        this.reservations = reservations;
        this.reservationService = reservationService;
        this.suiviReservations = suiviReservations;
    }

    public boolean existeNonLue(String destinataire) {
        return reservations.existeInvitationNonLue(destinataire);
    }

    public List<Notification> notifications(String destinataire) {
        return reservations.findAllByInvites_IdentifiantConnexionIgnoreCaseOrderByDateDebutDesc(destinataire)
                .stream()
                .map(reservation -> new Notification(reservation.getId(), reservation.getObjet(),
                        reservation.getSalle().getNom(), nomComplet(reservation.getEmploye()),
                        reservation.getDateDebut(), reservation.getDateFin(),
                        reservation.getInvitationsLues().stream().noneMatch(employe ->
                                employe.getIdentifiantConnexion().equalsIgnoreCase(destinataire))))
                .toList();
    }

    public ReservationInvitee consulter(Long id, String destinataire) {
        Reservation reservation = reservations.findByIdAndInvites_IdentifiantConnexionIgnoreCase(id, destinataire)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new ReservationInvitee(reservationService.resume(reservation), nomComplet(reservation.getEmploye()));
    }

    @Transactional
    public void marquerLue(Long id, String destinataire) {
        Reservation reservation = reservations.findForUpdateByIdAndInvites_IdentifiantConnexionIgnoreCase(id, destinataire)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        marquerInvitationLue(reservation, destinataire);
    }

    @Transactional
    public void marquerToutesLues(String destinataire) {
        reservations.findInvitationsNonLuesForUpdate(destinataire)
                .forEach(reservation -> marquerInvitationLue(reservation, destinataire));
        suiviReservations.marquerToutesLues(destinataire);
    }

    private void marquerInvitationLue(Reservation reservation, String destinataire) {
        Employe invite = reservation.getInvites().stream()
                .filter(employe -> employe.getIdentifiantConnexion().equalsIgnoreCase(destinataire))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        reservation.getInvitationsLues().add(invite);
    }

    private static String nomComplet(Employe employe) {
        return employe.getPrenom() + " " + employe.getNom();
    }

    public record Notification(Long id, String objet, String salle, String organisateur, LocalDateTime debut,
                               LocalDateTime fin, boolean nonLue) {
    }

    public record ReservationInvitee(ReservationResume reservation, String organisateur) {
    }
}
