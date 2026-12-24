package fr.stageflow.lite.web;

import fr.stageflow.lite.service.StageFlowService.OfferDetails;
import jakarta.validation.constraints.*;

public class OfferForm {
    @NotBlank @Size(max = 160)
    private String title;
    @NotBlank @Size(max = 4000)
    private String description;
    @NotBlank @Size(max = 100)
    private String filiere;
    @Min(1) @Max(104)
    private int durationWeeks = 12;
    @NotBlank @Size(max = 120)
    private String location;
    @Min(1) @Max(100)
    private int positions = 1;

    public OfferDetails toDetails() {
        return new OfferDetails(title, description, filiere, durationWeeks, location, positions);
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getFiliere() { return filiere; }
    public void setFiliere(String filiere) { this.filiere = filiere; }
    public int getDurationWeeks() { return durationWeeks; }
    public void setDurationWeeks(int durationWeeks) { this.durationWeeks = durationWeeks; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getPositions() { return positions; }
    public void setPositions(int positions) { this.positions = positions; }
}
