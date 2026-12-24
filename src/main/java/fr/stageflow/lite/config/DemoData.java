package fr.stageflow.lite.config;

import fr.stageflow.lite.domain.*;
import fr.stageflow.lite.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoData {
    @Bean
    CommandLineRunner loadDemoData(UserAccountRepository users, InternshipOfferRepository offers,
                                   StatusHistoryRepository history, PasswordEncoder encoder) {
        return args -> {
            if (users.count() > 0) return;
            String passwordHash = encoder.encode("DemoStage2026!");
            users.save(new UserAccount("etudiant.info", passwordHash, Role.STUDENT,
                    "Alex Martin", "Informatique", null));
            users.save(new UserAccount("etudiant.gi", passwordHash, Role.STUDENT,
                    "Camille Durand", "Génie industriel", null));
            UserAccount tutorNova = users.save(new UserAccount("tuteur.nova", passwordHash, Role.TUTOR,
                    "Nora Benali", null, "NovaTech"));
            UserAccount tutorAtelier = users.save(new UserAccount("tuteur.atelier", passwordHash, Role.TUTOR,
                    "Yanis Petit", null, "Atelier Vert"));
            UserAccount managerInfo = users.save(new UserAccount("responsable.info", passwordHash, Role.PROGRAM_MANAGER,
                    "Sofia Bernard", "Informatique", null));
            UserAccount managerGi = users.save(new UserAccount("responsable.gi", passwordHash, Role.PROGRAM_MANAGER,
                    "Hugo Laurent", "Génie industriel", null));

            InternshipOffer infoOffer = offers.save(new InternshipOffer(tutorNova, "Développement web",
                    "Concevoir une interface de suivi avec une équipe produit.", "Informatique", 16, "Rabat", 1));
            infoOffer.setStatus(OfferStatus.PUBLISHED);
            offers.save(infoOffer);
            history.save(new StatusHistory("OFFER", infoOffer.getId(), OfferStatus.SUBMITTED.name(),
                    OfferStatus.PUBLISHED.name(), managerInfo));
            InternshipOffer giOffer = offers.save(new InternshipOffer(tutorAtelier, "Optimisation des processus",
                    "Analyser et améliorer les flux d'un atelier de production.", "Génie industriel", 12, "Casablanca", 1));
            giOffer.setStatus(OfferStatus.PUBLISHED);
            offers.save(giOffer);
            history.save(new StatusHistory("OFFER", giOffer.getId(), OfferStatus.SUBMITTED.name(),
                    OfferStatus.PUBLISHED.name(), managerGi));
            offers.save(new InternshipOffer(tutorNova, "Assistant assurance qualité",
                    "Participer aux campagnes de tests et à l'amélioration continue.", "Informatique", 10, "Tanger", 1));
        };
    }
}
