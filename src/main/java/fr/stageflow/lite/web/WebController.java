package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.Role;
import fr.stageflow.lite.service.StageFlowService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {
    private final StageFlowService service;

    public WebController(StageFlowService service) {
        this.service = service;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Authentication authentication) {
        Role role = service.account(authentication.getName()).getRole();
        return switch (role) {
            case STUDENT -> "redirect:/etudiant";
            case TUTOR -> "redirect:/tuteur";
            case PROGRAM_MANAGER -> "redirect:/responsable";
        };
    }
}
