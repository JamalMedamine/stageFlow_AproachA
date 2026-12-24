package fr.stageflow.lite.domain;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "offer_id"}))
public class InternshipApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private UserAccount student;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private InternshipOffer offer;
    @Column(nullable = false, length = 5000)
    private String coverLetter;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    protected InternshipApplication() {}

    public InternshipApplication(UserAccount student, InternshipOffer offer, String coverLetter) {
        this.student = student;
        this.offer = offer;
        this.coverLetter = coverLetter;
    }

    public void setStatus(ApplicationStatus status) { this.status = status; }
    public Long getId() { return id; }
    public UserAccount getStudent() { return student; }
    public InternshipOffer getOffer() { return offer; }
    public String getCoverLetter() { return coverLetter; }
    public ApplicationStatus getStatus() { return status; }
}
