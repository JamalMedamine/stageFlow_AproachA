package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:stageflow-it;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class StageFlowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired InternshipOfferRepository offers;
    @Autowired InternshipApplicationRepository applications;
    @Autowired UserAccountRepository users;

    @Test
    @WithMockUser(username = "etudiant.info", roles = "STUDENT")
    void studentSeesOnlyPublishedOffersForOwnTrackAndCannotEnterTutorArea() throws Exception {
        mvc.perform(get("/etudiant"))
                .andExpect(status().isOk())
                .andExpect(view().name("student"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Développement web")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Optimisation des processus"))));
        mvc.perform(get("/tuteur")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "etudiant.info", roles = "STUDENT")
    void studentApplicationIsPersistedAndHistorized() throws Exception {
        InternshipOffer offer = offers.findByFiliereAndStatus("Informatique", OfferStatus.PUBLISHED).get(0);
        mvc.perform(post("/etudiant/offres/{id}/candidater", offer.getId())
                        .with(csrf()).param("lettre", "Je souhaite rejoindre votre équipe."))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/etudiant"));
        org.junit.jupiter.api.Assertions.assertTrue(applications.existsByStudentUsernameAndOfferId("etudiant.info", offer.getId()));
    }

    @Test
    @WithMockUser(username = "tuteur.atelier", roles = "TUTOR")
    void tutorCannotEditAnOfferOwnedByAnotherCompany() throws Exception {
        InternshipOffer infoOffer = offers.findByFiliereAndStatus("Informatique", OfferStatus.PUBLISHED).get(0);
        mvc.perform(get("/tuteur/offres/{id}/modifier", infoOffer.getId())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "responsable.gi", roles = "PROGRAM_MANAGER")
    void programManagerDashboardIsScopedToTheirFiliere() throws Exception {
        mvc.perform(get("/responsable"))
                .andExpect(status().isOk())
                .andExpect(view().name("manager"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Optimisation des processus")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Développement web"))));
        mvc.perform(post("/responsable/offres/1/publier").with(csrf())).andExpect(status().isForbidden());
    }
}
