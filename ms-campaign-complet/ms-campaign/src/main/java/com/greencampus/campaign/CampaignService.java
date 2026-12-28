package com.greencampus.campaign;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CampaignService {
    private final CampaignRepository campaigns;
    private final PlantingRepository plantings;
    private final SiteGateway sites;
    private final ApplicationEventPublisher events;
    private final MeterRegistry metrics;

    public CampaignService(CampaignRepository campaigns, PlantingRepository plantings, SiteGateway sites,
                           ApplicationEventPublisher events, MeterRegistry metrics) {
        this.campaigns = campaigns; this.plantings = plantings; this.sites = sites;
        this.events = events; this.metrics = metrics;
    }

    public Campaign create(String title, LocalDate date, int treeGoal, int maxPlaces, Long siteId) {
        SiteClient.SiteDto site = sites.getSite(siteId);
        if (!"AVAILABLE".equals(site.status())) throw error(HttpStatus.CONFLICT, "Site non disponible");
        long reserved = campaigns.findBySiteIdAndStatus(siteId, CampaignStatus.OPEN)
                .stream().mapToLong(Campaign::getTreeGoal).sum();
        if (reserved + treeGoal > site.capacity()) throw error(HttpStatus.CONFLICT, "Capacité du site insuffisante");
        return campaigns.save(new Campaign(title, date, treeGoal, maxPlaces, siteId));
    }

    public List<Campaign> findAll() { return campaigns.findAll(); }

    public Campaign find(Long id) {
        return campaigns.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Campagne introuvable"));
    }

    @Transactional
    public Planting plant(Long campaignId, Long volunteerId, int trees) {
        Campaign campaign = find(campaignId);
        if (campaign.getStatus() != CampaignStatus.OPEN) throw error(HttpStatus.CONFLICT, "Campagne non ouverte");
        campaign.addTrees(trees);
        events.publishEvent(new TreePlanted(volunteerId, campaignId, trees));
        return plantings.save(new Planting(campaignId, volunteerId, trees));
    }

    @Transactional
    public Campaign changeStatus(Long id, CampaignStatus status) {
        Campaign campaign = find(id);
        if (campaign.getStatus() == CampaignStatus.COMPLETED) throw error(HttpStatus.CONFLICT, "Campagne terminée");
        campaign.setStatus(status);
        return campaign;
    }

    private static ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
