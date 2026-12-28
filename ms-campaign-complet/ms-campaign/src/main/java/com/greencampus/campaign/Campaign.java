package com.greencampus.campaign;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Campaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    private long version;
    private String title;
    private LocalDate date;
    private int treeGoal;
    private int plantedTrees;
    private int maxPlaces;
    private Long siteId;
    @Enumerated(EnumType.STRING)
    private CampaignStatus status = CampaignStatus.OPEN;

    protected Campaign() {}

    public Campaign(String title, LocalDate date, int treeGoal, int maxPlaces, Long siteId) {
        this.title = title; this.date = date; this.treeGoal = treeGoal;
        this.maxPlaces = maxPlaces; this.siteId = siteId;
    }

    public void addTrees(int trees) { plantedTrees += trees; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getDate() { return date; }
    public int getTreeGoal() { return treeGoal; }
    public int getPlantedTrees() { return plantedTrees; }
    public int getMaxPlaces() { return maxPlaces; }
    public Long getSiteId() { return siteId; }
    public CampaignStatus getStatus() { return status; }
}
