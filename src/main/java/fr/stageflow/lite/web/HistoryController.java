package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/historique")
public class HistoryController {
    private final StageFlowService service;

    public HistoryController(StageFlowService service) {
        this.service = service;
    }

    @GetMapping("/offre/{id}")
    public String offerHistory(@PathVariable Long id, Model model,
                               org.springframework.security.core.Authentication authentication) {
        model.addAttribute("titre", "Historique de l'offre");
        model.addAttribute("entries", service.offerHistory(authentication.getName(), id));
        return "history";
    }

    @GetMapping("/candidature/{id}")
    public String applicationHistory(@PathVariable Long id, Model model,
                                     org.springframework.security.core.Authentication authentication) {
        model.addAttribute("titre", "Historique de la candidature");
        model.addAttribute("entries", service.applicationHistory(authentication.getName(), id));
        return "history";
    }
}
