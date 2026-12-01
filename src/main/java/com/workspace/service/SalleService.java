package com.workspace.service;

import com.workspace.dto.SalleForm;
import com.workspace.dto.SalleResume;
import com.workspace.dto.SalleStatistiques;
import com.workspace.model.EtatEquipement;
import com.workspace.model.Equipement;
import com.workspace.model.MobiliteEquipement;
import com.workspace.model.Reservation;
import com.workspace.model.Salle;
import com.workspace.repository.EquipementRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.SalleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Validated
@Transactional(readOnly = true)
public class SalleService {

    private final SalleRepository salleRepository;
    private final ReservationRepository reservationRepository;
    private final EquipementRepository equipementRepository;
    private final NotificationReservationService notificationsReservation;
    private final JournalRetoursService journalRetours;
    private final ReservationService horaire;

    public SalleService(SalleRepository salleRepository, ReservationRepository reservationRepository,
                        EquipementRepository equipementRepository, NotificationReservationService notificationsReservation,
                        JournalRetoursService journalRetours, ReservationService horaire) {
        this.salleRepository = salleRepository;
        this.reservationRepository = reservationRepository;
        this.equipementRepository = equipementRepository;
        this.notificationsReservation = notificationsReservation;
        this.journalRetours = journalRetours;
        this.horaire = horaire;
    }

    public List<SalleResume> rechercher(String recherche, int capaciteMin) {
        String nom = recherche == null ? "" : recherche.strip();
        return salleRepository
                .findByNomContainingIgnoreCaseAndCapaciteGreaterThanEqualOrderByNomAsc(nom, Math.max(0, capaciteMin))
                .stream()
                .map(SalleService::resume)
                .toList();
    }

    public SalleStatistiques statistiques(LocalDateTime instant) {
        long total = salleRepository.count();
        long occupees = reservationRepository.countSallesOccupees(instant);
        return new SalleStatistiques(total, occupees, total - occupees);
    }

    public SalleResume consulter(Long id) {
        return resume(trouver(id));
    }

    public SalleForm preparerModification(Long id) {
        Salle salle = trouver(id);
        SalleForm form = new SalleForm();
        form.setNom(salle.getNom());
        form.setCapacite(salle.getCapacite());
        form.setLocalisation(salle.getLocalisation());
        return form;
    }

    @Transactional
    public Long creer(@NotNull @Valid SalleForm form) {
        Salle salle = new Salle(form.getNom(), form.getCapacite(), form.getLocalisation());
        return salleRepository.save(salle).getId();
    }

    @Transactional
    public void modifier(Long id, @NotNull @Valid SalleForm form) {
        Salle salle = salleRepository.findForReservationById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
        if (form.getCapacite() < salle.getCapacite()
                && reservationRepository.existsBySalle_IdAndDateFinAfterAndNombreParticipantsGreaterThan(
                        id, horaire.maintenant(), form.getCapacite())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette capacité est insuffisante pour au moins une réservation en cours ou à venir.");
        }
        salle.setNom(form.getNom());
        salle.setCapacite(form.getCapacite());
        salle.setLocalisation(form.getLocalisation());
    }

    @Transactional
    public long supprimer(Long id) {
        Salle salle = salleRepository.findForReservationById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
        List<Equipement> equipements = equipementRepository.findForUpdateBySalleIdOrderById(id);
        if (equipements.stream().anyMatch(SalleService::reaffectationRequise)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Réaffectez les équipements fixes ou en maintenance avant de supprimer cette salle.");
        }
        List<Reservation> reservations = reservationRepository.findAllBySalle_IdOrderById(id);
        String message = "Un administrateur a supprimé la salle « " + salle.getNom()
                + " ». La réservation a été annulée.";
        reservations.forEach(reservation -> {
            journalRetours.archiver(reservation);
            notificationsReservation.notifierSuppressionRessource(reservation, message);
        });
        reservationRepository.deleteAll(reservations);
        reservationRepository.flush();
        equipements.forEach(equipement -> {
            equipement.setSalle(null);
            equipement.setEtat(EtatEquipement.DISPONIBLE);
        });
        equipementRepository.flush();
        salleRepository.delete(salle);
        return reservations.size();
    }

    public List<EquipementAReloger> equipementsAReloger(Long salleId) {
        return equipementRepository.findAllBySalleId(salleId).stream()
                .filter(SalleService::reaffectationRequise)
                .map(equipement -> new EquipementAReloger(equipement.getId(), equipement.getNom(),
                        equipement.getReference(), equipement.getMobilite().getLibelle(),
                        equipement.getEtat().getLibelle()))
                .toList();
    }

    @Transactional
    public void reaffecterAvantSuppression(Long salleId, Long equipementId, Long destinationId) {
        if (salleId.equals(destinationId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez une autre salle.");
        }
        Salle destination = salleRepository.findForReservationById(destinationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle de destination introuvable."));
        Equipement equipement = equipementRepository.findForReservationById(equipementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Équipement introuvable."));
        if (equipement.getSalle() == null || !salleId.equals(equipement.getSalle().getId())
                || !reaffectationRequise(equipement)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cet équipement ne bloque plus la suppression de cette salle.");
        }

        equipement.setSalle(destination);
        if (equipement.getEtat() != EtatEquipement.MAINTENANCE) {
            equipement.setEtat(EtatEquipement.AFFECTE);
        }
    }

    private static boolean reaffectationRequise(Equipement equipement) {
        return equipement.getMobilite() == MobiliteEquipement.FIXE
                || equipement.getEtat() == EtatEquipement.MAINTENANCE;
    }

    public record EquipementAReloger(Long id, String nom, String reference, String mobilite, String etat) {
    }

    public long nombreReservations(Long salleId) {
        return reservationRepository.countBySalle_Id(salleId);
    }

    public long nombreEquipements(Long salleId) {
        return equipementRepository.countBySalleId(salleId);
    }

    private static SalleResume resume(Salle salle) {
        return new SalleResume(salle.getId(), salle.getNom(), salle.getCapacite(), salle.getLocalisation());
    }

    private Salle trouver(Long id) {
        return salleRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable"));
    }
}
