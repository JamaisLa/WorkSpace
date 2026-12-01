package com.workspace;

import com.workspace.dto.ReservationForm;
import com.workspace.dto.ReservationEquipementForm;
import com.workspace.dto.DisponibiliteHeure;
import com.workspace.model.Employe;
import com.workspace.model.Equipement;
import com.workspace.model.MobiliteEquipement;
import com.workspace.model.Reservation;
import com.workspace.model.RoleEmploye;
import com.workspace.model.Salle;
import com.workspace.model.TypeEquipement;
import com.workspace.repository.EmployeRepository;
import com.workspace.repository.EquipementRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.SalleRepository;
import com.workspace.repository.TypeEquipementRepository;
import com.workspace.service.ReservationService;
import com.workspace.service.EquipementService;
import com.workspace.service.NotificationReservationService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:modification-tests")
@Transactional
class ReservationModificationTests {
    @Autowired
    private ReservationService service;
    @Autowired
    private ReservationRepository reservations;
    @Autowired
    private SalleRepository salles;
    @Autowired
    private EmployeRepository employes;
    @Autowired
    private EquipementRepository equipements;
    @Autowired
    private TypeEquipementRepository types;
    @Autowired
    private EquipementService equipementService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private NotificationReservationService notificationsAnnulation;

    @Test
    void supprimerUnEquipementPrevientSeulementLesProprietairesDesReservationsFutures() {
        Employe proprietaire = employe("camille");
        Salle salle = salles.save(new Salle("Salle A", 8, "Étage 1"));
        Equipement supprime = equipement("CAM-01");
        Equipement conserve = equipements.save(new Equipement("Caméra de secours", "CAM-02",
                MobiliteEquipement.MOBILE, supprime.getTypeEquipement(), null));
        LocalDateTime debut = service.maintenant().plusDays(1);
        Long reservationSalle = creerReservation(salle, proprietaire, debut,
                debut.plusHours(1), 2, Set.of(supprime));
        employe("lou");
        ReservationEquipementForm formulaireMateriel = new ReservationEquipementForm();
        formulaireMateriel.setObjet("Tournage");
        formulaireMateriel.setDateDebut(debut.plusHours(1));
        formulaireMateriel.setDateFin(debut.plusHours(2));
        formulaireMateriel.setEquipementIds(Set.of(supprime.getId(), conserve.getId()));
        Long reservationMateriel = service.creerReservationEquipements(formulaireMateriel, "lou");
        Long reservationVide = creerReservation(null, proprietaire, debut.minusDays(3),
                debut.minusDays(2), 1, Set.of(supprime));

        equipementService.supprimer(supprime.getId());
        equipements.flush();
        entityManager.clear();

        assertThat(equipements.findById(supprime.getId())).isEmpty();
        assertThat(equipements.findById(conserve.getId())).isPresent();
        assertThat(reservations.findById(reservationSalle)).isEmpty();
        assertThat(reservations.findById(reservationMateriel)).isEmpty();
        assertThat(reservations.findById(reservationVide)).isEmpty();
        assertThat(notificationsAnnulation.lister("camille")).singleElement().satisfies(notification -> {
            assertThat(notification.getDebut()).isEqualTo(debut);
            assertThat(notification.getMessage()).contains("CAM-01");
        });
        assertThat(notificationsAnnulation.lister("lou")).singleElement().satisfies(notification -> {
            assertThat(notification.getObjet()).isEqualTo("Tournage");
            assertThat(notification.getMessage()).contains("Caméra mobile", "CAM-01", "annulée");
            assertThat(notification.isLue()).isFalse();
        });
    }

    @Test
    void modifieSaReservationEtIgnoreSesPropresConflits() {
        Employe proprietaire = employe("camille");
        Salle salle = salles.save(new Salle("Salle A", 8, "Étage 1"));
        Equipement equipement = equipement("CAM-01");
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salle, proprietaire, debut, debut.plusHours(1), 2, Set.of(equipement));

        Employe invite = employe("lou");
        reservations.findById(id).orElseThrow().getInvites().add(invite);
        ReservationForm initial = service.preparerModification(id, "camille");
        assertThat(initial.getParticipantIds()).containsExactly(invite.getId());
        assertThat(initial.getObjet()).isEqualTo("Réunion initiale");
        assertThat(initial.getEquipementIds()).containsExactly(equipement.getId());

        Salle nouvelleSalle = salles.save(new Salle("Salle B", 8, "Étage 2"));
        ReservationForm changements = formulaire(nouvelleSalle, debut, debut.plusHours(2), 4,
                Set.of(equipement.getId()));
        changements.setObjet("Réunion modifiée");
        changements.setParticipantIds(initial.getParticipantIds());
        service.modifier(id, changements, "camille");
        reservations.flush();

        Reservation miseAJour = reservations.findById(id).orElseThrow();
        assertThat(miseAJour.getObjet()).isEqualTo("Réunion modifiée");
        assertThat(miseAJour.getDateFin()).isEqualTo(debut.plusHours(2));
        assertThat(miseAJour.getNombreParticipants()).isEqualTo(4);
        assertThat(miseAJour.getInvites()).extracting(Employe::getId).containsExactly(invite.getId());
        assertThat(miseAJour.getEquipements()).extracting(Equipement::getId).containsExactly(equipement.getId());

        assertThat(notificationsAnnulation.lister("camille")).isEmpty();
        assertThat(notificationsAnnulation.lister("lou")).singleElement().satisfies(notification -> {
            assertThat(notification.isModification()).isTrue();
            assertThat(notification.isLue()).isFalse();
            assertThat(notification.getMessage()).contains("Nouveau créneau", "01/03/2027 12:00",
                    "Nouvelle salle « Salle B »", "Nouveau motif « Réunion modifiée »");
        });

        changements.setEquipementIds(Set.of());
        service.modifier(id, changements, "camille");
        assertThat(notificationsAnnulation.lister("lou")).hasSize(1);
    }

    @Test
    void seulLeProprietairePeutModifierLaReservation() {
        Employe proprietaire = employe("camille");
        employe("lou");
        Salle salle = salles.save(new Salle("Salle A", 8, "Étage 1"));
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salle, proprietaire, debut, debut.plusHours(1), 2, Set.of());

        assertThatThrownBy(() -> service.modifier(id, formulaire(salle, debut, debut.plusHours(2), 3, Set.of()), "lou"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erreur -> assertThat(erreur.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(reservations.findById(id).orElseThrow().getDateFin()).isEqualTo(debut.plusHours(1));
    }

    @Test
    void peutChangerLaSalleSiLeNouveauCreneauEstLibre() {
        Employe proprietaire = employe("camille");
        Salle salleInitiale = salles.save(new Salle("Salle A", 8, "Étage 1"));
        Salle nouvelleSalle = salles.save(new Salle("Salle B", 8, "Étage 2"));
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salleInitiale, proprietaire, debut, debut.plusHours(1), 2, Set.of());

        service.modifier(id, formulaire(nouvelleSalle, debut, debut.plusHours(1), 3, Set.of()), "camille");
        reservations.flush();

        assertThat(reservations.findById(id).orElseThrow().getSalle().getId()).isEqualTo(nouvelleSalle.getId());
    }

    @Test
    void refuseUnCreneauEnConflitAvecUneAutreReservation() {
        Employe proprietaire = employe("camille");
        Employe autre = employe("lou");
        Salle salle = salles.save(new Salle("Salle A", 8, "Étage 1"));
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salle, proprietaire, debut, debut.plusHours(1), 2, Set.of());
        creerReservation(salle, autre, debut.plusHours(1), debut.plusHours(2), 2, Set.of());

        var disponibilitesCreation = service.disponibilites(debut.toLocalDate()).getFirst().heures();
        var disponibilitesModification = service.disponibilites(debut.toLocalDate(), id).getFirst().heures();
        assertThat(disponibilitesCreation.subList(10, 12))
                .extracting(DisponibiliteHeure::disponible).containsExactly(false, false);
        assertThat(disponibilitesModification.subList(10, 12))
                .extracting(DisponibiliteHeure::disponible).containsExactly(true, false);

        assertThatThrownBy(() -> service.modifier(id,
                formulaire(salle, debut.plusMinutes(30), debut.plusHours(2), 3, Set.of()), "camille"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erreur -> assertThat(erreur.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void refuseUnNombreDeParticipantsSuperieurALaCapacite() {
        Employe proprietaire = employe("camille");
        Salle salle = salles.save(new Salle("Petite salle", 4, "Étage 1"));
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salle, proprietaire, debut, debut.plusHours(1), 2, Set.of());

        assertThatThrownBy(() -> service.modifier(id,
                formulaire(salle, debut, debut.plusHours(1), 5, Set.of()), "camille"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erreur -> assertThat(erreur.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void refuseUnEquipementDejaReserveSurLeNouveauCreneau() {
        Employe proprietaire = employe("camille");
        Employe autre = employe("lou");
        Salle salleA = salles.save(new Salle("Salle A", 8, "Étage 1"));
        Salle salleB = salles.save(new Salle("Salle B", 8, "Étage 2"));
        Equipement equipement = equipement("CAM-02");
        LocalDateTime debut = LocalDateTime.of(2027, 3, 1, 10, 0);
        Long id = creerReservation(salleA, proprietaire, debut, debut.plusHours(1), 2, Set.of());
        creerReservation(salleB, autre, debut, debut.plusHours(1), 2, Set.of(equipement));

        assertThatThrownBy(() -> service.modifier(id,
                formulaire(salleA, debut, debut.plusHours(1), 3, Set.of(equipement.getId())), "camille"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        erreur -> assertThat(erreur.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    private Employe employe(String identifiant) {
        return employes.save(new Employe("Nom", "Prénom", identifiant + "@example.test",
                identifiant, "0600000000", "hash", RoleEmploye.EMPLOYE));
    }

    private Equipement equipement(String reference) {
        TypeEquipement type = types.save(new TypeEquipement("Caméra"));
        return equipements.save(new Equipement("Caméra mobile", reference,
                MobiliteEquipement.MOBILE, type, null));
    }

    private Long creerReservation(Salle salle, Employe employe, LocalDateTime debut,
                                  LocalDateTime fin, int participants, Set<Equipement> materiel) {
        return reservations.saveAndFlush(new Reservation(salle, employe, debut, fin,
                "Réunion initiale", participants, materiel)).getId();
    }

    private ReservationForm formulaire(Salle salle, LocalDateTime debut, LocalDateTime fin,
                                       int participants, Set<Long> equipementIds) {
        ReservationForm formulaire = new ReservationForm();
        formulaire.setSalleId(salle.getId());
        formulaire.setObjet("Réunion modifiée");
        formulaire.setDateDebut(debut);
        formulaire.setDateFin(fin);
        formulaire.setNombreParticipants(participants);
        formulaire.setEquipementIds(equipementIds);
        return formulaire;
    }
}
