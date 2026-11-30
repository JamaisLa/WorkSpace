package com.workspace;

import com.workspace.dto.ReservationForm;
import com.workspace.model.Employe;
import com.workspace.model.Equipement;
import com.workspace.model.MobiliteEquipement;
import com.workspace.model.TypeEquipement;
import com.workspace.model.RoleEmploye;
import com.workspace.model.Salle;
import com.workspace.repository.EmployeRepository;
import com.workspace.repository.EquipementRepository;
import com.workspace.repository.TypeEquipementRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.SalleRepository;
import com.workspace.service.InvitationService;
import com.workspace.service.EquipementService;
import com.workspace.service.NotificationReservationService;
import com.workspace.service.SalleService;
import com.workspace.service.ReservationService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:invitation-tests")
@Transactional
class InvitationTests {
    @Autowired
    private InvitationService invitations;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private ReservationRepository reservations;
    @Autowired
    private SalleRepository salles;
    @Autowired
    private EmployeRepository employes;

    @Autowired
    private NotificationReservationService annulations;
    @Autowired
    private EquipementRepository equipements;
    @Autowired
    private TypeEquipementRepository types;
    @Autowired
    private EquipementService equipementService;
    @Autowired
    private SalleService salleService;

    @Autowired
    private WebApplicationContext contexteWeb;

    @Autowired
    private EntityManager entityManager;

    @Test
    void toutMarquerCommeLuesNeConcerneQueLeCompteConnecte() throws Exception {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        Employe lou = creerEmploye("lou", RoleEmploye.EMPLOYE);
        Employe alex = creerEmploye("alex", RoleEmploye.EMPLOYE);

        ReservationForm form = formulaire();
        form.setParticipantIds(Set.of(lou.getId(), alex.getId()));
        Long id = reservationService.creer(form, "camille");
        form.setObjet("Réunion modifiée");
        reservationService.modifier(id, form, "camille");
        form.setDateDebut(form.getDateFin());
        form.setDateFin(form.getDateDebut().plusHours(1));
        Long idAnnulee = reservationService.creer(form, "camille");
        reservationService.annuler(idAnnulee, "camille");

        var mvc = MockMvcBuilders.webAppContextSetup(contexteWeb).build();
        var principal = UsernamePasswordAuthenticationToken.authenticated("lou", null, Set.of());
        String avant = mvc.perform(get("/notifications").principal(principal))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(avant).contains("Tout marquer comme lues", "· Modification", "· Annulation");
        assertThat(invitations.existeNonLue("lou")).isTrue();
        assertThat(annulations.existeNonLue("lou")).isTrue();

        mvc.perform(post("/notifications/tout-lire").principal(principal))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/notifications/tout-lire").principal(principal))
                .andExpect(status().is3xxRedirection());
        entityManager.clear();

        String apres = mvc.perform(get("/notifications").principal(principal))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(apres).contains("· Modification", "· Annulation", "vous a ajouté à cette réunion")
                .doesNotContain("Tout marquer comme lues", "Notification non lue", "Marquer comme lue");
        assertThat(invitations.existeNonLue("lou")).isFalse();
        assertThat(annulations.existeNonLue("lou")).isFalse();
        assertThat(invitations.existeNonLue("alex")).isTrue();
        assertThat(annulations.existeNonLue("alex")).isTrue();
    }

    @Test
    void leFormulaireAfficheLesComptesInvitables() throws Exception {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        creerEmploye("lou", RoleEmploye.EMPLOYE);
        creerEmploye("gestionnaire", RoleEmploye.ADMIN);

        String page = MockMvcBuilders.webAppContextSetup(contexteWeb).build()
                .perform(get("/reservations/nouvelle/formulaire")
                        .principal(UsernamePasswordAuthenticationToken.authenticated("camille", null, Set.of())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).contains("rechercheParticipant", "aria-controls=\"menuParticipants\"", "name=\"participantIds\"", "lou Martin", "Retirer lou Martin")
                .doesNotContain("camille Martin", "gestionnaire Martin", "lou@example.test");
    }

    @Test
    void invitationPriveeEtSupprimeeAvecLaReservation() throws Exception {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        Employe invite = creerEmploye("lou", RoleEmploye.EMPLOYE);
        creerEmploye("alex", RoleEmploye.EMPLOYE);
        ReservationForm form = formulaire();
        var mvc = MockMvcBuilders.webAppContextSetup(contexteWeb).build();

        mvc.perform(post("/reservations")
                        .principal(UsernamePasswordAuthenticationToken.authenticated("camille", null, Set.of()))
                        .param("salleId", form.getSalleId().toString())
                        .param("objet", form.getObjet())
                        .param("dateDebut", form.getDateDebut().toString())
                        .param("dateFin", form.getDateFin().toString())
                        .param("nombreParticipants", "1")
                        .param("participantIds", invite.getId().toString()))
                .andExpect(status().is3xxRedirection());

        Long id = reservationService.mesReservations("camille").getFirst().id();
        String page = mvc.perform(get("/notifications")
                        .principal(UsernamePasswordAuthenticationToken.authenticated("lou", null, Set.of())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("camille Martin vous a ajouté à cette réunion.", "Salle de réunion",
                "Notification non lue", "Marquer comme lue", "font-bold");
        assertThat(invitations.existeNonLue("lou")).isTrue();
        assertThat(invitations.existeNonLue("alex")).isFalse();

        var lou = UsernamePasswordAuthenticationToken.authenticated("lou", null, Set.of());
        var alex = UsernamePasswordAuthenticationToken.authenticated("alex", null, Set.of());
        String liste = mvc.perform(get("/reservations").principal(lou))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(liste).contains("Invité par camille Martin", "/reservations/invitations/" + id);

        String detail = mvc.perform(get("/reservations/invitations/{id}", id).principal(lou))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(detail).contains("Invité par camille Martin", "Lecture seule")
                .doesNotContain("Annuler la réservation", "Modifier la réservation");
        mvc.perform(get("/reservations/invitations/{id}", id).principal(alex))
                .andExpect(status().isNotFound());
        mvc.perform(post("/notifications/{id}/lire", id).principal(alex))
                .andExpect(status().isNotFound());

        mvc.perform(post("/notifications/{id}/lire", id).principal(lou))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/notifications/{id}/lire", id).principal(lou))
                .andExpect(status().is3xxRedirection());
        assertThat(invitations.existeNonLue("lou")).isFalse();
        String lue = mvc.perform(get("/notifications").principal(lou))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(lue).contains("camille Martin vous a ajouté à cette réunion.")
                .doesNotContain("Notification non lue", "Marquer comme lue", "font-bold");

        assertThat(invitations.notifications("lou"))
                .singleElement().extracting(InvitationService.Notification::objet).isEqualTo("Réunion");
        assertThat(invitations.notifications("alex")).isEmpty();

        reservationService.annuler(id, "camille");
        reservations.flush();
        assertThat(invitations.notifications("lou")).isEmpty();
        assertThat(annulations.lister("camille")).isEmpty();
        assertThat(annulations.lister("alex")).isEmpty();
        var annulation = annulations.lister("lou").getFirst();
        assertThat(annulations.existeNonLue("lou")).isTrue();
        String pageAnnulation = mvc.perform(get("/notifications").principal(lou))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(pageAnnulation).contains("Réunion · Annulation", "camille Martin a annulé la réunion.",
                "Notification non lue");
        mvc.perform(post("/notifications/annulations/{id}/lire", annulation.getId()).principal(alex))
                .andExpect(status().isNotFound());
        mvc.perform(post("/notifications/annulations/{id}/lire", annulation.getId()).principal(lou))
                .andExpect(status().is3xxRedirection());
        assertThat(annulations.existeNonLue("lou")).isFalse();
    }

    @Test
    void laSuppressionDeRessourcesAnnuleLesReservationsEtPrevientLesPersonnesConcernees() {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        Employe invite = creerEmploye("lou", RoleEmploye.EMPLOYE);
        TypeEquipement type = types.save(new TypeEquipement("Projecteur"));
        Equipement equipement = equipements.save(new Equipement("Projecteur portable", "PROJ-02",
                MobiliteEquipement.MOBILE, type, null));

        ReservationForm form = formulaire();
        form.setParticipantIds(Set.of(invite.getId()));
        form.setEquipementIds(Set.of(equipement.getId()));
        Long avecEquipement = reservationService.creer(form, "camille");
        form.setDateDebut(form.getDateFin());
        form.setDateFin(form.getDateDebut().plusHours(1));
        form.setEquipementIds(Set.of());
        Long sansEquipement = reservationService.creer(form, "camille");

        equipementService.supprimer(equipement.getId());
        equipements.flush();

        assertThat(reservations.existsById(avecEquipement)).isFalse();
        assertThat(reservations.existsById(sansEquipement)).isTrue();
        assertThat(equipements.existsById(equipement.getId())).isFalse();
        assertThat(annulations.lister("camille")).singleElement()
                .satisfies(notification -> assertThat(notification.getMessage()).contains("Projecteur portable", "PROJ-02"));
        assertThat(annulations.lister("lou")).hasSize(1);

        assertThat(salleService.supprimer(form.getSalleId())).isEqualTo(1);
        salles.flush();

        assertThat(reservations.existsById(sansEquipement)).isFalse();
        assertThat(annulations.lister("camille")).hasSize(2);
        assertThat(annulations.lister("lou")).hasSize(2)
                .first().satisfies(notification -> assertThat(notification.getMessage()).contains("Salle de réunion"));
    }

    @Test
    void leTotalDoitCouvrirLesInvites() {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        Employe lou = creerEmploye("lou", RoleEmploye.EMPLOYE);
        Employe alex = creerEmploye("alex", RoleEmploye.EMPLOYE);
        ReservationForm form = formulaire();
        form.setNombreParticipants(1);
        form.setParticipantIds(Set.of(lou.getId(), alex.getId()));

        assertThatThrownBy(() -> reservationService.creer(form, "camille"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("inférieur au nombre d’invités");
    }

    @Test
    void unEmployeNePeutPasInviterUnAdministrateur() {
        creerEmploye("camille", RoleEmploye.EMPLOYE);
        Employe admin = creerEmploye("gestionnaire", RoleEmploye.ADMIN);
        ReservationForm form = formulaire();
        form.setParticipantIds(Set.of(admin.getId()));

        assertThat(reservationService.participantsDisponibles("camille"))
                .noneMatch(participant -> participant.id().equals(admin.getId()));
        assertThatThrownBy(() -> reservationService.creer(form, "camille"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("ne peut pas être invité");
    }

    private ReservationForm formulaire() {
        Salle salle = salles.save(new Salle("Salle de réunion", 8, "Étage 1"));
        var debut = reservationService.maintenant().plusDays(1).withHour(10).withMinute(0);
        ReservationForm form = new ReservationForm();
        form.setSalleId(salle.getId());
        form.setDateDebut(debut);
        form.setDateFin(debut.plusHours(1));
        form.setObjet("Réunion");
        form.setNombreParticipants(2);
        return form;
    }

    private Employe creerEmploye(String identifiant, RoleEmploye role) {
        return employes.save(new Employe("Martin", identifiant, identifiant + "@example.test",
                identifiant, null, "hash", role));
    }
}
