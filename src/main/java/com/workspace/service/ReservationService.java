package com.workspace.service;

import com.workspace.dto.ReservationForm;
import com.workspace.dto.ReservationEquipementForm;
import com.workspace.dto.ReservationResume;
import com.workspace.dto.DisponibiliteHeure;
import com.workspace.dto.DisponibiliteSalle;
import com.workspace.model.Employe;
import com.workspace.model.RoleEmploye;
import com.workspace.model.Equipement;
import com.workspace.model.EtatEquipement;
import com.workspace.model.MobiliteEquipement;
import com.workspace.model.Reservation;
import com.workspace.model.Salle;
import com.workspace.repository.EmployeRepository;
import com.workspace.repository.EquipementRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.SalleRepository;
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
    private static final DateTimeFormatter DATE_AFFICHAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter HEURE_AFFICHAGE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_HEURE_FORMULAIRE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ReservationRepository reservationRepository;
    private final SalleRepository salleRepository;
    private final EmployeRepository employeRepository;
    private final EquipementRepository equipementRepository;
    private final ZoneId zoneId;
    private final NotificationReservationService notificationsReservation;
    private final JournalRetoursService journalRetours;

    public ReservationService(ReservationRepository reservationRepository,
                              SalleRepository salleRepository,
                              EmployeRepository employeRepository,
                              EquipementRepository equipementRepository,
                              NotificationReservationService notificationsReservation,
                              JournalRetoursService journalRetours,
                              @Value("${workspace.time-zone:Europe/Paris}") String fuseauHoraire) {
        this.reservationRepository = reservationRepository;
        this.salleRepository = salleRepository;
        this.employeRepository = employeRepository;
        this.equipementRepository = equipementRepository;
        this.notificationsReservation = notificationsReservation;
        this.journalRetours = journalRetours;
        this.zoneId = ZoneId.of(fuseauHoraire);
    }

    public LocalDateTime maintenant() {
        return LocalDateTime.now(zoneId).truncatedTo(ChronoUnit.MINUTES);
    }

    public LocalDate aujourdHui() {
        return LocalDate.now(zoneId);
    }

    public List<DisponibiliteSalle> disponibilites(LocalDate date) {
        return disponibilites(date, null);
    }

    public List<DisponibiliteSalle> disponibilites(LocalDate date, Long reservationIgnoreeId) {
        LocalDateTime debutJournee = date.atStartOfDay();
        LocalDateTime finJournee = date.plusDays(1).atStartOfDay();
        Map<Long, List<Reservation>> reservationsParSalle = reservationRepository
                .findAllByDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(finJournee, debutJournee)
                .stream()
                .filter(reservation -> reservation.getSalle() != null)
                .filter(reservation -> !reservation.getId().equals(reservationIgnoreeId))
                .collect(Collectors.groupingBy(reservation -> reservation.getSalle().getId()));

        return salleRepository.findByNomContainingIgnoreCaseAndCapaciteGreaterThanEqualOrderByNomAsc("", 0)
                .stream()
                .map(salle -> new DisponibiliteSalle(salle.getId(), salle.getNom(), salle.getCapacite(),
                        construireHeures(date, reservationsParSalle.getOrDefault(salle.getId(), List.of()))))
                .toList();
    }

    public List<ParticipantDisponible> participantsDisponibles(String identifiantEmploye) {
        Employe organisateur = employeRepository.findByIdentifiantConnexionIgnoreCase(identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        return employeRepository.findAllByIdNotOrderByNomAscPrenomAsc(organisateur.getId()).stream()
                .filter(participant -> peutInviter(organisateur, participant))
                .map(participant -> new ParticipantDisponible(participant.getId(), participant.getPrenom(),
                        participant.getNom()))
                .toList();
    }

    public record ParticipantDisponible(Long id, String prenom, String nom) {
    }

    private Set<Employe> verifierParticipants(ReservationForm form, Employe organisateur) {
        Set<Long> ids = form.getParticipantIds();
        if (ids.size() > form.getNombreParticipants()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le nombre de participants ne peut pas être inférieur au nombre d’invités.");
        }
        List<Employe> participants = employeRepository.findAllById(ids);
        if (participants.size() != ids.size() || participants.stream().anyMatch(participant ->
                participant.getId().equals(organisateur.getId()) || !peutInviter(organisateur, participant))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un des comptes sélectionnés ne peut pas être invité.");
        }
        return Set.copyOf(participants);
    }

    private boolean peutInviter(Employe organisateur, Employe participant) {
        return organisateur.getRole() == RoleEmploye.ADMIN || participant.getRole() == RoleEmploye.EMPLOYE;
    }

    public List<Equipement> equipementsReservables() {
        return equipementRepository.findAllByMobiliteAndEtatNotOrderByNomAsc(
                MobiliteEquipement.MOBILE, EtatEquipement.MAINTENANCE);
    }

    public List<ReservationResume> mesReservations(String identifiantEmploye) {
        return mesReservationsDeType(identifiantEmploye, false);
    }

    public List<ReservationResume> mesReservationsEquipements(String identifiantEmploye) {
        return mesReservationsDeType(identifiantEmploye, true);
    }

    private List<ReservationResume> mesReservationsDeType(String identifiantEmploye, boolean equipementSeul) {
        Employe employe = employeRepository.findByIdentifiantConnexionIgnoreCase(identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        return reservationRepository.findAllByEmploye_IdOrderByDateDebutDesc(employe.getId()).stream()
                .map(this::resume)
                .filter(reservation -> reservation.reservationEquipementSeule() == equipementSeul)
                .toList();
    }

    public ReservationResume consulter(Long id, String identifiantEmploye) {
        return resume(trouverReservation(id, identifiantEmploye));
    }

    public ReservationForm preparerModification(Long id, String identifiantEmploye) {
        Reservation reservation = trouverReservation(id, identifiantEmploye);
        verifierModificationPossible(reservation);
        ReservationForm form = new ReservationForm();
        form.setSalleId(reservation.getSalle().getId());
        form.setObjet(reservation.getObjet());
        form.setDateDebut(reservation.getDateDebut());
        form.setDateFin(reservation.getDateFin());
        form.setNombreParticipants(reservation.getNombreParticipants());
        form.setEquipementIds(reservation.getEquipements().stream()
                .map(Equipement::getId)
                .collect(Collectors.toSet()));
        form.setParticipantIds(reservation.getInvites().stream().map(Employe::getId).collect(Collectors.toSet()));
        return form;
    }

    @Transactional
    public void modifier(Long id, @NotNull @Valid ReservationForm form, @NotNull String identifiantEmploye) {
        Reservation reservation = trouverReservation(id, identifiantEmploye);
        verifierModificationPossible(reservation);
        Salle salle = salleRepository.findForReservationById(form.getSalleId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable."));

        verifierCreneau(salle, form, id);
        Set<Equipement> equipements = verifierEquipements(form, id);

        Set<Employe> invites = verifierParticipants(form, reservation.getEmploye());
        Set<Employe> invitesConserves = new LinkedHashSet<>(reservation.getInvites());
        invitesConserves.retainAll(invites);
        List<String> changements = decrireChangements(reservation, salle, form);

        reservation.getInvitationsLues().retainAll(invites);
        reservation.getInvites().retainAll(invites);
        reservation.getInvites().addAll(invites);
        reservation.setSalle(salle);
        reservation.setDateDebut(form.getDateDebut());
        reservation.setDateFin(form.getDateFin());
        reservation.setObjet(form.getObjet());
        reservation.setNombreParticipants(form.getNombreParticipants());
        reservation.setEquipements(equipements);
        if (!invitesConserves.isEmpty() && !changements.isEmpty()) {
            notificationsReservation.notifierModification(reservation, invitesConserves,
                    "La réunion a été modifiée. " + String.join(" ", changements));
        }
    }

    private List<String> decrireChangements(Reservation reservation, Salle salle, ReservationForm form) {
        List<String> changements = new ArrayList<>();
        if (!reservation.getDateDebut().equals(form.getDateDebut())
                || !reservation.getDateFin().equals(form.getDateFin())) {
            changements.add("Nouveau créneau du " + DATE_AFFICHAGE.format(form.getDateDebut())
                    + " au " + DATE_AFFICHAGE.format(form.getDateFin()) + ".");
        }
        if (!reservation.getSalle().getId().equals(salle.getId())) {
            changements.add("Nouvelle salle « " + salle.getNom() + " ».");
        }
        if (!reservation.getObjet().equals(form.getObjet())) {
            changements.add("Nouveau motif « " + form.getObjet() + " ».");
        }
        return changements;
    }

    @Transactional
    public void annuler(Long id, String identifiantEmploye) {
        Reservation reservation = reservationRepository
                .findForUpdateByIdAndEmploye_IdentifiantConnexionIgnoreCase(id, identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (!reservation.getDateFin().isAfter(maintenant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une réservation terminée doit être supprimée depuis l’historique.");
        }
        notificationsReservation.notifierInvites(reservation);
        reservationRepository.delete(reservation);
    }

    @Transactional
    public void supprimerHistorique(Long id, String identifiantEmploye) {
        Reservation reservation = reservationRepository
                .findForUpdateByIdAndEmploye_IdentifiantConnexionIgnoreCase(id, identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getDateFin().isAfter(maintenant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seules les réservations terminées peuvent être supprimées de l’historique.");
        }
        journalRetours.archiver(reservation);
        reservationRepository.delete(reservation);
    }

    private Reservation trouverReservation(Long id, String identifiantEmploye) {
        return reservationRepository.findByIdAndEmploye_IdentifiantConnexionIgnoreCase(id, identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
    }

    @Transactional
    public Long creer(@NotNull @Valid ReservationForm form, @NotNull String identifiantEmploye) {
        Salle salle = salleRepository.findForReservationById(form.getSalleId()).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Salle introuvable."));
        Employe employe = employeRepository.findByIdentifiantConnexionIgnoreCase(identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));

        verifierCreneau(salle, form, null);
        Set<Equipement> equipements = verifierEquipements(form, null);

        Reservation reservation = new Reservation(salle, employe, form.getDateDebut(), form.getDateFin(),
                form.getObjet(), form.getNombreParticipants(), equipements);
        reservation.getInvites().addAll(verifierParticipants(form, employe));
        return reservationRepository.save(reservation).getId();
    }

    @Transactional
    public Long creerReservationEquipements(@NotNull @Valid ReservationEquipementForm form,
                                             @NotNull String identifiantEmploye) {
        verifierPeriode(form.getDateDebut(), form.getDateFin());
        Employe employe = employeRepository.findByIdentifiantConnexionIgnoreCase(identifiantEmploye)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable."));
        Set<Equipement> equipements = verifierEquipements(form.getEquipementIds(), form.getDateDebut(),
                form.getDateFin(), null);
        Reservation reservation = new Reservation(null, employe, form.getDateDebut(), form.getDateFin(),
                form.getObjet(), 1, equipements);
        return reservationRepository.save(reservation).getId();
    }

    private void verifierModificationPossible(Reservation reservation) {
        if (reservation.getSalle() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Les réservations d’équipement seul ne peuvent pas être modifiées ici.");
        }
        if (!reservation.getDateDebut().isAfter(maintenant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Une réservation commencée ou passée ne peut plus être modifiée.");
        }
    }

    private void verifierCreneau(Salle salle, ReservationForm form, Long reservationId) {
        verifierPeriode(form.getDateDebut(), form.getDateFin());
        if (form.getNombreParticipants() > salle.getCapacite()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le nombre de participants dépasse la capacité de la salle.");
        }
        boolean salleOccupee = reservationId == null
                ? reservationRepository.existsBySalle_IdAndDateDebutLessThanAndDateFinGreaterThan(
                        salle.getId(), form.getDateFin(), form.getDateDebut())
                : reservationRepository.existsBySalle_IdAndDateDebutLessThanAndDateFinGreaterThanAndIdNot(
                        salle.getId(), form.getDateFin(), form.getDateDebut(), reservationId);
        if (salleOccupee) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La salle est déjà réservée sur ce créneau.");
        }
    }

    private void verifierPeriode(LocalDateTime dateDebut, LocalDateTime dateFin) {
        if (dateDebut.isBefore(maintenant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La date et l’heure de début doivent être dans le futur.");
        }
        if (!dateFin.isAfter(dateDebut)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La fin de la réservation doit être après son début.");
        }
    }

    private Set<Equipement> verifierEquipements(ReservationForm form, Long reservationId) {
        return verifierEquipements(form.getEquipementIds(), form.getDateDebut(), form.getDateFin(), reservationId);
    }

    private Set<Equipement> verifierEquipements(Set<Long> ids, LocalDateTime dateDebut,
                                                LocalDateTime dateFin, Long reservationId) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }

        Set<Equipement> equipements = new LinkedHashSet<>();

        // Verrouiller les équipements par identifiant croissant pour les demandes portant sur plusieurs équipements.
        for (Long id : ids.stream().sorted().toList()) {
            Equipement equipement = equipementRepository.findForReservationById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Un équipement sélectionné est introuvable."));
            if (equipement.getMobilite() != MobiliteEquipement.MOBILE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Seuls les équipements mobiles peuvent être réservés.");
            }
            if (equipement.getEtat() == EtatEquipement.MAINTENANCE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un équipement en maintenance ne peut pas être réservé.");
            }
            boolean equipementOccupe = reservationId == null
                    ? reservationRepository.existsByEquipements_IdAndDateDebutLessThanAndDateFinGreaterThan(
                            equipement.getId(), dateFin, dateDebut)
                    : reservationRepository.existsByEquipements_IdAndDateDebutLessThanAndDateFinGreaterThanAndIdNot(
                            equipement.getId(), dateFin, dateDebut, reservationId);
            if (equipementOccupe) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un équipement sélectionné est déjà réservé sur ce créneau.");
            }
            equipements.add(equipement);
        }
        return equipements;
    }

    ReservationResume resume(Reservation reservation) {
        boolean equipementSeul = reservation.getSalle() == null;
        List<String> nomsEquipements = reservation.getEquipements().stream()
                .map(Equipement::getNom)
                .sorted()
                .toList();
        return new ReservationResume(reservation.getId(), reservation.getObjet(),
                DATE_AFFICHAGE.format(reservation.getDateDebut()), DATE_AFFICHAGE.format(reservation.getDateFin()),
                equipementSeul ? "Sans salle (équipement seul)" : reservation.getSalle().getNom(),
                equipementSeul ? null : reservation.getNombreParticipants(), nomsEquipements,
                !equipementSeul && reservation.getDateDebut().isAfter(maintenant()),
                !reservation.getDateFin().isAfter(maintenant()), equipementSeul);
    }

    private List<DisponibiliteHeure> construireHeures(LocalDate date, List<Reservation> reservations) {
        LocalDateTime maintenant = maintenant();
        int premiereHeure = date.isEqual(maintenant.toLocalDate())
                ? maintenant.getHour() + (maintenant.getMinute() == 0 ? 0 : 1)
                : 0;
        return java.util.stream.IntStream.range(premiereHeure, 24)
                .mapToObj(heure -> {
                    LocalDateTime debut = date.atTime(heure, 0);
                    LocalDateTime fin = debut.plusHours(1);
                    List<Reservation> conflits = reservations.stream()
                            .filter(reservation -> reservation.getDateDebut().isBefore(fin)
                                    && reservation.getDateFin().isAfter(debut))
                            .toList();
                    boolean reservee = !conflits.isEmpty();
                    String description = conflits.stream()
                            .map(reservation -> "Réservée de " + formaterIntervalle(reservation, date))
                            .collect(Collectors.joining(" ; "));
                    String plage = conflits.stream()
                            .filter(reservation -> !reservation.getDateDebut().isBefore(debut))
                            .map(reservation -> formaterIntervalle(reservation, date))
                            .collect(Collectors.joining(" · "));
                    if (plage.isEmpty() && heure == 0 && conflits.stream()
                            .anyMatch(reservation -> reservation.getDateDebut().isBefore(debut))) {
                        plage = "En cours";
                    }
                    return new DisponibiliteHeure(HEURE_AFFICHAGE.format(debut),
                            DATE_HEURE_FORMULAIRE.format(debut), !reservee,
                            reservee, plage, description);
                })
                .toList();
    }

    private static String formaterIntervalle(Reservation reservation, LocalDate date) {
        LocalDateTime debut = reservation.getDateDebut();
        LocalDateTime fin = reservation.getDateFin();
        if (debut.toLocalDate().equals(date) && fin.toLocalDate().equals(date)) {
            return HEURE_AFFICHAGE.format(debut) + "–" + HEURE_AFFICHAGE.format(fin);
        }
        return DATE_AFFICHAGE.format(debut) + "–" + DATE_AFFICHAGE.format(fin);
    }
}
