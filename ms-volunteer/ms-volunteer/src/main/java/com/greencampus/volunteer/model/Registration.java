package com.greencampus.volunteer.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Registration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long volunteerId;
    @Column(nullable = false)
    private Long campaignId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;
    @Column(nullable = false)
    private Instant createdAt;

    protected Registration() {}

    public Registration(Long volunteerId, Long campaignId) {
        this.volunteerId = volunteerId;
        this.campaignId = campaignId;
        this.status = RegistrationStatus.ACTIVE;
        this.createdAt = Instant.now();
    }

    public void cancel() { this.status = RegistrationStatus.CANCELLED; }

    public Long getId() { return id; }
    public Long getVolunteerId() { return volunteerId; }
    public Long getCampaignId() { return campaignId; }
    public RegistrationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
