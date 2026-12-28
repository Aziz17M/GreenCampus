package com.greencampus.reward.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Historique des points gagnes par un benevole, un enregistrement par evenement traite.
 */
@Entity
@Table(name = "points_history",
        indexes = @Index(name = "idx_points_history_volunteer", columnList = "volunteer_id"))
public class PointsHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "volunteer_id", nullable = false)
    private Long volunteerId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "trees_planted", nullable = false)
    private int treesPlanted;

    @Column(name = "points", nullable = false)
    private long points;

    /** Cle d'idempotence de l'evenement (id:eventId ou topic:partition:offset). */
    @Column(name = "event_key", nullable = false, unique = true, length = 255)
    private String eventKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PointsHistory() {
        // requis par JPA
    }

    public PointsHistory(Long volunteerId, Long campaignId, int treesPlanted, long points, String eventKey, Instant createdAt) {
        this.volunteerId = volunteerId;
        this.campaignId = campaignId;
        this.treesPlanted = treesPlanted;
        this.points = points;
        this.eventKey = eventKey;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getVolunteerId() {
        return volunteerId;
    }

    public Long getCampaignId() {
        return campaignId;
    }

    public int getTreesPlanted() {
        return treesPlanted;
    }

    public long getPoints() {
        return points;
    }

    public String getEventKey() {
        return eventKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
