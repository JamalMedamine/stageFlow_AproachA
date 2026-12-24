package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/etudiant")
@Validated
public class StudentController {
    private final StageFlowService service;

    public StudentController(StageFlowService service) {
        this.service = service;
    }

    @GetMapping
    public String index(@RequestParam(required = false) String recherche,
                        @RequestParam(required = false) String lieu, Model model,
                        org.springframework.security.core.Authentication authentication) {
        String username = authentication.getName();
        model.addAttribute("account", service.account(username));
        model.addAttribute("offers", service.publishedOffers(username, recherche, lieu));
        model.addAttribute("applications", service.studentApplications(username));
        model.addAttribute("recherche", recherche);
        model.addAttribute("lieu", lieu);
        return "student";
    }

    @PostMapping("/offres/{id}/candidater")
    public String apply(@PathVariable Long id, @RequestParam @NotBlank String lettre,
                        org.springframework.security.core.Authentication authentication, RedirectAttributes redirect) {
        service.apply(authentication.getName(), id, lettre);
        redirect.addFlashAttribute("message", "Votre candidature a été envoyée.");
        return "redirect:/etudiant";
    }

    @PostMapping("/candidatures/{id}/retirer")
    public String withdraw(@PathVariable Long id, org.springframework.security.core.Authentication authentication,
                           RedirectAttributes redirect) {
        service.withdrawApplication(authentication.getName(), id);
        redirect.addFlashAttribute("message", "Votre candidature a été retirée.");
        return "redirect:/etudiant";
    }

    @PostMapping("/candidatures/{id}/accepter")
    public String accept(@PathVariable Long id, org.springframework.security.core.Authentication authentication,
                         RedirectAttributes redirect) {
        service.acceptApplication(authentication.getName(), id);
        redirect.addFlashAttribute("message", "Stage accepté. Vos autres candidatures actives ont été retirées.");
        return "redirect:/etudiant";
    }
}
