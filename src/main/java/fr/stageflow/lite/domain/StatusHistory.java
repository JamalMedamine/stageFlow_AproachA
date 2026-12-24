package fr.stageflow.lite.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class StatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String entityType;
    @Column(nullable = false)
    private Long entityId;
    private String oldStatus;
    @Column(nullable = false)
    private String newStatus;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private UserAccount actor;
    @Column(nullable = false)
    private Instant changedAt;

    protected StatusHistory() {}

    public StatusHistory(String entityType, Long entityId, String oldStatus, String newStatus, UserAccount actor) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.actor = actor;
        this.changedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEntityType() { return entityType; }
    public Long getEntityId() { return entityId; }
    public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    public UserAccount getActor() { return actor; }
    public Instant getChangedAt() { return changedAt; }
}
