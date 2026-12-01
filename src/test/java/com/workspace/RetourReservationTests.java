package com.workspace;

import com.workspace.model.Employe;
import com.workspace.model.Equipement;
import com.workspace.model.EtatEquipement;
import com.workspace.model.MobiliteEquipement;
import com.workspace.model.Reservation;
import com.workspace.model.RoleEmploye;
import com.workspace.model.Salle;
import com.workspace.model.TypeEquipement;
import com.workspace.repository.EmployeRepository;
import com.workspace.repository.EquipementRepository;
import com.workspace.repository.SalleRepository;
import com.workspace.repository.TypeEquipementRepository;
import com.workspace.repository.ReservationRepository;
import com.workspace.repository.NotificationReservationRepository;
import com.workspace.service.EquipementService;
import com.workspace.service.ReservationService;
import com.workspace.service.SalleService;
import com.workspace.service.RetourReservationService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:retour-reservation-tests")
@Transactional
class RetourReservationTests {
    @Autowired private EmployeRepository employes;
    @Autowired private ReservationRepository reservations;
    @Autowired private NotificationReservationRepository notifications;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ReservationService reservationService;
    @Autowired private SalleRepository salles;
    @Autowired private SalleService salleService;
    @Autowired private EquipementRepository equipements;
    @Autowired private EquipementService equipementService;
    @Autowired private TypeEquipementRepository types;
    @Autowired private RetourReservationService retours;
    @Autowired private WebApplicationContext contexteWeb;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter securite;

    @Test
    void uneReservationCreeUnRetourEnAttente() {
        Long id = reservation(-1);
        assertThat(jdbc.queryForObject("select statut from retour_reservation where reservation_id = ?",
                String.class, id)).isEqualTo("EN_ATTENTE");
    }

    private Long reservation(int decalageJours) {
        return reservation(decalageJours, null, Set.of());
    }

    private Long reservation(int decalageJours, Salle salle, Set<Equipement> materiel) {
        Employe employe = employes.findByIdentifiantConnexionIgnoreCase("alex@example.invalid")
                .orElseGet(() -> employes.save(new Employe("Martin", "Alex", "alex@example.invalid",
                        "alex@example.invalid", null, "hash-test", RoleEmploye.EMPLOYE)));
        LocalDateTime debut = LocalDateTime.now().plusDays(decalageJours);
        return reservations.saveAndFlush(new Reservation(salle, employe, debut, debut.plusHours(1),
                "Retour démo", 1, materiel)).getId();
    }

    @Test
    void lesLogsSontReservesAuxAdministrateurs() throws Exception {
        reservation(-1);
        var mvc = mvc();
        mvc.perform(get("/admin/logs").session(session("alex@example.invalid", "ROLE_EMPLOYE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/logs").session(session("admin", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("En attente")));
        mvc.perform(get("/admin/logs/export").session(session("admin", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Retour démo")));
    }

    @Test
    void soumetOuIgnoreUnRetourSeulementApresLaFin() throws Exception {
        String terminee = "/reservations/" + reservation(-1);
        String ignoree = "/reservations/" + reservation(-2);
        String future = "/reservations/" + reservation(1);
        MockHttpSession organisateur = session("alex@example.invalid", "ROLE_EMPLOYE");
        var mvc = mvc();
        String page = mvc.perform(get(terminee).session(organisateur))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pas de retour")))
                .andReturn().getResponse().getContentAsString();
        var csrf = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(page);
        assertThat(csrf.find()).isTrue();
        String jeton = csrf.group(1);

        mvc.perform(post(future + "/retour/ignorer").session(organisateur).param("_csrf", jeton))
                .andExpect(status().isConflict());
        mvc.perform(post(terminee + "/retour").session(organisateur).param("_csrf", jeton).param("note", "6"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(terminee + "/retour").session(organisateur).param("_csrf", jeton)
                        .param("note", "3").param("signalement", "Cable defectueux"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post(terminee + "/retour/ignorer").session(organisateur).param("_csrf", jeton))
                .andExpect(status().isConflict());
        mvc.perform(post(ignoree + "/retour/ignorer").session(organisateur).param("_csrf", jeton))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/logs/export").session(session("admin", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Satisfaction : 3/5")))
                .andExpect(content().string(containsString("Signalement : Cable defectueux")))
                .andExpect(content().string(containsString("Statut : Sans retour")));
    }

    @Test
    void reaffecteLeMaterielBloquantAvantDeSupprimerLaSalle() throws Exception {
        Salle salle = salles.save(new Salle("Atlas", 6, "Bâtiment A"));
        Salle destination = salles.save(new Salle("Horizon", 6, "Bâtiment A"));
        TypeEquipement type = types.save(new TypeEquipement("Type fixe"));
        Equipement fixe = equipements.save(new Equipement("Écran", "FIXE-01", MobiliteEquipement.FIXE, type, salle));
        Equipement maintenance = new Equipement("Caméra", "MAINT-01", MobiliteEquipement.MOBILE, type, salle);
        maintenance.setEtat(EtatEquipement.MAINTENANCE);
        equipements.save(maintenance);
        Equipement mobile = equipements.save(new Equipement("Projecteur", "MOB-01", MobiliteEquipement.MOBILE, type, salle));
        Long reservationId = reservation(1, salle, Set.of(mobile));

        var mvc = mvc();
        String api = "/api/v1/salles/" + salle.getId();
        String confirmation = "/salles/" + salle.getId() + "/supprimer";
        MockHttpSession admin = session("admin", "ROLE_ADMIN");
        String page = mvc.perform(get(confirmation).session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("FIXE-01")))
                .andExpect(content().string(containsString("MAINT-01")))
                .andExpect(content().string(containsString("disabled=\"disabled\"")))
                .andReturn().getResponse().getContentAsString();
        var csrf = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(page);
        assertThat(csrf.find()).isTrue();
        String jeton = csrf.group(1);

        mvc.perform(delete(api).header("Authorization", "Basic YWRtaW46YWRtaW4="))
                .andExpect(status().isConflict());
        assertThat(reservations.findById(reservationId)).isPresent();

        for (Equipement equipement : Set.of(fixe, maintenance)) {
            mvc.perform(post(confirmation + "/reaffecter").session(admin).param("_csrf", jeton)
                            .param("equipementId", equipement.getId().toString())
                            .param("destinationId", destination.getId().toString()))
                    .andExpect(status().is3xxRedirection());
        }

        mvc.perform(delete(api).header("Authorization", "Basic YWRtaW46YWRtaW4="))
                .andExpect(status().isNoContent());
        assertThat(fixe.getSalle().getId()).isEqualTo(destination.getId());
        assertThat(maintenance.getSalle().getId()).isEqualTo(destination.getId());
        assertThat(maintenance.getEtat()).isEqualTo(EtatEquipement.MAINTENANCE);
        assertThat(mobile.getSalle()).isNull();
        assertThat(mobile.getEtat()).isEqualTo(EtatEquipement.DISPONIBLE);
    }

    enum Suppression { HISTORIQUE, SALLE, EQUIPEMENT }

    @ParameterizedTest
    @EnumSource(Suppression.class)
    void conserveUnSignalementApresSuppressionDeLaReservation(Suppression suppression) throws Exception {
        Salle salle = salles.save(new Salle("Atlas", 6, "Bâtiment A"));
        TypeEquipement type = types.save(new TypeEquipement("Type pour archivage"));
        Equipement equipement = equipements.save(new Equipement("Projecteur", "ARCHIVE-01",
                MobiliteEquipement.MOBILE, type, null));
        Long id = reservation(-1, salle, Set.of(equipement));
        retours.soumettre(id, "alex@example.invalid", 2, "Salle froide", "Câble cassé");
        Long future = reservation(1, salle, Set.of(equipement));
        LocalDateTime debutFutur = reservations.findById(future).orElseThrow().getDateDebut();
        switch (suppression) {
            case HISTORIQUE -> reservationService.supprimerHistorique(id, "alex@example.invalid");
            case SALLE -> salleService.supprimer(salle.getId());
            case EQUIPEMENT -> equipementService.supprimer(equipement.getId());
        }
        reservations.flush();

        assertThat(reservations.findById(id)).isEmpty();
        if (suppression != Suppression.HISTORIQUE) {
            assertThat(notifications.findAllByDestinataire_IdentifiantConnexionIgnoreCaseOrderByIdDesc(
                    "alex@example.invalid")).extracting(notification -> notification.getDebut())
                    .containsExactly(debutFutur);
        }
        assertThat(jdbc.queryForObject("select count(*) from archive_retour_reservation where reservation_id = ?",
                Integer.class, id)).isEqualTo(1);
        mvc().perform(get("/admin/logs/export").session(session("admin", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Signalement : Câble cassé")))
                .andExpect(content().string(containsString("Salle : Atlas")))
                .andExpect(content().string(containsString("Équipements : Projecteur")));
    }

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(contexteWeb).addFilters(securite).build();
    }

    private static MockHttpSession session(String identifiant, String role) {
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                identifiant, "", AuthorityUtils.createAuthorityList(role)));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexte);
        return session;
    }
}
