package fr.stageflow.lite.domain;

import jakarta.persistence.*;

@Entity
public class InternshipOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private UserAccount tutor;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, length = 4000)
    private String description;
    @Column(nullable = false)
    private String filiere;
    @Column(nullable = false)
    private int durationWeeks;
    @Column(nullable = false)
    private String location;
    @Column(nullable = false)
    private int positions;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferStatus status = OfferStatus.DRAFT;
    @Column(length = 1000)
    private String refusalReason;

    protected InternshipOffer() {}

    public InternshipOffer(UserAccount tutor, String title, String description, String filiere,
                           int durationWeeks, String location, int positions) {
        this.tutor = tutor;
        updateDetails(title, description, filiere, durationWeeks, location, positions);
    }

    public void updateDetails(String title, String description, String filiere, int durationWeeks, String location, int positions) {
        this.title = title;
        this.description = description;
        this.filiere = filiere;
        this.durationWeeks = durationWeeks;
        this.location = location;
        this.positions = positions;
    }

    public void setStatus(OfferStatus status) { this.status = status; }
    public void setRefusalReason(String refusalReason) { this.refusalReason = refusalReason; }
    public Long getId() { return id; }
    public UserAccount getTutor() { return tutor; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getFiliere() { return filiere; }
    public int getDurationWeeks() { return durationWeeks; }
    public String getLocation() { return location; }
    public int getPositions() { return positions; }
    public OfferStatus getStatus() { return status; }
    public String getRefusalReason() { return refusalReason; }
}
