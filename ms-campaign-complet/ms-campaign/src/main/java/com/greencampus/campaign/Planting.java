package com.greencampus.campaign;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Planting {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long campaignId;
    private Long volunteerId;
    private int treesPlanted;
    private Instant plantedAt = Instant.now();

    protected Planting() {}

    public Planting(Long campaignId, Long volunteerId, int treesPlanted) {
        this.campaignId = campaignId; this.volunteerId = volunteerId; this.treesPlanted = treesPlanted;
    }

    public Long getId() { return id; }
    public Long getCampaignId() { return campaignId; }
    public Long getVolunteerId() { return volunteerId; }
    public int getTreesPlanted() { return treesPlanted; }
    public Instant getPlantedAt() { return plantedAt; }
}
