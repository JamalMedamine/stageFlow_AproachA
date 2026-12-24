package fr.stageflow.lite.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@ControllerAdvice
public class ErrorControllerAdvice {
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden(Exception exception, Model model) {
        model.addAttribute("code", 403);
        model.addAttribute("message", "Vous n'avez pas les droits nécessaires pour cette action.");
        return "error";
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String invalidRequest(Exception exception, Model model) {
        model.addAttribute("code", 400);
        model.addAttribute("message", exception.getMessage());
        return "error";
    }

    @ExceptionHandler(ResponseStatusException.class)
    public String notFound(ResponseStatusException exception, Model model, jakarta.servlet.http.HttpServletResponse response) {
        response.setStatus(exception.getStatusCode().value());
        model.addAttribute("code", exception.getStatusCode().value());
        model.addAttribute("message", exception.getStatusCode().is4xxClientError() ? "La ressource demandée est introuvable." : "Une erreur est survenue.");
        return "error";
    }
}
