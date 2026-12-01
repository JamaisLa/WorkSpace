package com.workspace;

import com.workspace.model.Employe;
import com.workspace.model.RoleEmploye;
import com.workspace.repository.EmployeRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:salle-rest-tests")
@Transactional
class SalleRestTests {
    private static final String SALLES = "/api/v1/salles";
    private static final String SALLE_JSON = """
            {"nom":"Atlas REST","capacite":6,"localisation":"Bâtiment A"}
            """;
    private static final String ADMIN = basic("admin", "admin");
    private static final String EMPLOYE = basic("api@example.invalid", "mot-de-passe");

    @Autowired
    private WebApplicationContext contexteWeb;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securite;
    @Autowired
    private EmployeRepository employes;
    @Autowired
    private PasswordEncoder motsDePasse;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexteWeb).addFilters(securite).build();
        employes.save(new Employe("Martin", "Alex", "api@example.invalid", "api@example.invalid", null,
                motsDePasse.encode("mot-de-passe"), RoleEmploye.EMPLOYE));
    }

    @Test
    void crudComplet() throws Exception {
        String salle = mvc.perform(post(SALLES).header(HttpHeaders.AUTHORIZATION, ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(SALLE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nom").value("Atlas REST"))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        mvc.perform(get(SALLES).param("q", "Atlas").param("capaciteMin", "6")
                        .header(HttpHeaders.AUTHORIZATION, EMPLOYE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Atlas REST"));
        mvc.perform(get(salle).header(HttpHeaders.AUTHORIZATION, EMPLOYE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacite").value(6));
        mvc.perform(put(salle).header(HttpHeaders.AUTHORIZATION, ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SALLE_JSON.replace("\"capacite\":6", "\"capacite\":12")))
                .andExpect(status().isNoContent());
        mvc.perform(get(salle).header(HttpHeaders.AUTHORIZATION, ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacite").value(12));
        mvc.perform(delete(salle).header(HttpHeaders.AUTHORIZATION, ADMIN))
                .andExpect(status().isNoContent());
        mvc.perform(get(salle).header(HttpHeaders.AUTHORIZATION, ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void controleAccesEtValidation() throws Exception {
        mvc.perform(get(SALLES)).andExpect(status().isUnauthorized());
        mvc.perform(post(SALLES).header(HttpHeaders.AUTHORIZATION, EMPLOYE)
                        .contentType(MediaType.APPLICATION_JSON).content(SALLE_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(post(SALLES).header(HttpHeaders.AUTHORIZATION, ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/salles")).andExpect(status().is3xxRedirection());
    }

    private static String basic(String identifiant, String motDePasse) {
        return "Basic " + Base64.getEncoder().encodeToString(
                (identifiant + ":" + motDePasse).getBytes(StandardCharsets.UTF_8));
    }
}
