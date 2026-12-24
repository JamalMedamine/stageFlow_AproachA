package fr.stageflow.lite.web;

import fr.stageflow.lite.domain.InternshipOffer;
import fr.stageflow.lite.service.StageFlowService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tuteur")
public class TutorController {
    private final StageFlowService service;

    public TutorController(StageFlowService service) {
        this.service = service;
    }

    @GetMapping
    public String index(Model model, org.springframework.security.core.Authentication authentication) {
        String username = authentication.getName();
        model.addAttribute("account", service.account(username));
        model.addAttribute("offers", service.tutorOffers(username));
        model.addAttribute("applications", service.tutorApplications(username));
        return "tutor";
    }

    @GetMapping("/offres/nouvelle")
    public String newOffer(Model model) {
        model.addAttribute("offerForm", new OfferForm());
        model.addAttribute("edition", false);
        return "offer-form";
    }

    @PostMapping("/offres")
    public String create(@Valid @ModelAttribute OfferForm offerForm, BindingResult result, Model model,
                         org.springframework.security.core.Authentication authentication) {
        if (result.hasErrors()) {
            model.addAttribute("edition", false);
            return "offer-form";
        }
        service.createOffer(authentication.getName(), offerForm.toDetails());
        return "redirect:/tuteur";
    }

    @GetMapping("/offres/{id}/modifier")
    public String edit(@PathVariable Long id, Model model, org.springframework.security.core.Authentication authentication) {
        InternshipOffer offer = service.tutorOffers(authentication.getName()).stream()
                .filter(item -> item.getId().equals(id)).findFirst()
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Offre inaccessible."));
        OfferForm form = new OfferForm();
        form.setTitle(offer.getTitle());
        form.setDescription(offer.getDescription());
        form.setFiliere(offer.getFiliere());
        form.setDurationWeeks(offer.getDurationWeeks());
        form.setLocation(offer.getLocation());
        form.setPositions(offer.getPositions());
        model.addAttribute("offerForm", form);
        model.addAttribute("edition", true);
        model.addAttribute("offerId", id);
        return "offer-form";
    }

    @PostMapping("/offres/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute OfferForm offerForm, BindingResult result,
                         Model model,
                         org.springframework.security.core.Authentication authentication) {
        if (result.hasErrors()) {
            model.addAttribute("edition", true);
            model.addAttribute("offerId", id);
            return "offer-form";
        }
        service.updateOffer(authentication.getName(), id, offerForm.toDetails());
        return "redirect:/tuteur";
    }

    @PostMapping("/offres/{id}/soumettre")
    public String submit(@PathVariable Long id, org.springframework.security.core.Authentication authentication,
                         RedirectAttributes redirect) {
        service.submitOffer(authentication.getName(), id);
        redirect.addFlashAttribute("message", "L'offre a été soumise à validation.");
        return "redirect:/tuteur";
    }

    @PostMapping("/candidatures/{id}/statut")
    public String updateApplicationStatus(@PathVariable Long id, @RequestParam String statut,
                                          org.springframework.security.core.Authentication authentication,
                                          RedirectAttributes redirect) {
        service.updateApplicationStatus(authentication.getName(), id,
                fr.stageflow.lite.domain.ApplicationStatus.valueOf(statut));
        redirect.addFlashAttribute("message", "Le statut de la candidature a été mis à jour.");
        return "redirect:/tuteur";
    }
}
