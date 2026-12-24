package fr.stageflow.lite.web;

import org.springframework.stereotype.Component;

@Component("statusLabels")
public class StatusLabels {
    public String label(String status) {
        return switch (status) {
            case "DRAFT" -> "Brouillon";
            case "SUBMITTED" -> "Soumise";
            case "PUBLISHED" -> "Publiée";
            case "FILLED" -> "Pourvue";
            case "UNDER_REVIEW" -> "En étude";
            case "SELECTED" -> "Retenue";
            case "REJECTED" -> "Refusée";
            case "WITHDRAWN" -> "Retirée";
            case "ACCEPTED" -> "Acceptée";
            default -> status;
        };
    }
}
