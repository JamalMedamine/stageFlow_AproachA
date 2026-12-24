package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/responsable")
public class ProgramManagerController {
    private final StageFlowService service;

    public ProgramManagerController(StageFlowService service) {
        this.service = service;
    }

    @GetMapping
    public String index(Model model, org.springframework.security.core.Authentication authentication) {
        String username = authentication.getName();
        model.addAttribute("account", service.account(username));
        model.addAttribute("dashboard", service.dashboard(username));
        return "manager";
    }

    @PostMapping("/offres/{id}/publier")
    public String publish(@PathVariable Long id, org.springframework.security.core.Authentication authentication,
                          RedirectAttributes redirect) {
        service.publishOffer(authentication.getName(), id);
        redirect.addFlashAttribute("message", "L'offre est publiée.");
        return "redirect:/responsable";
    }

    @PostMapping("/offres/{id}/refuser")
    public String refuse(@PathVariable Long id, @RequestParam String motif,
                         org.springframework.security.core.Authentication authentication, RedirectAttributes redirect) {
        service.refuseOffer(authentication.getName(), id, motif);
        redirect.addFlashAttribute("message", "L'offre a été refusée et renvoyée en brouillon.");
        return "redirect:/responsable";
    }
}
