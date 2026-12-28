package com.greencampus.site.config;

import com.greencampus.site.model.Site;
import com.greencampus.site.model.SiteStatus;
import com.greencampus.site.repository.SiteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Données de démonstration au premier démarrage uniquement.
 * Le site 1 (capacité 1000, AVAILABLE) remplace le faux service ms-weather/tools/fake_site.py
 * et satisfait les requests.http de ms-weather (siteId: 1).
 */
@Component
@ConditionalOnProperty(name = "app.site.seed-enabled", havingValue = "true", matchIfMissing = true)
public class SiteDataInitializer implements CommandLineRunner {
    private final SiteRepository sites;

    public SiteDataInitializer(SiteRepository sites) { this.sites = sites; }

    @Override
    public void run(String... args) {
        if (sites.count() > 0) return;
        sites.save(new Site("Campus Central", 36.8065, 10.1815, 5000, 1000, "Limoneux", SiteStatus.AVAILABLE));
        sites.save(new Site("Parc Nord", 36.8200, 10.1700, 3000, 600, "Argileux", SiteStatus.AVAILABLE));
        sites.save(new Site("Terrain Ouest", 36.7900, 10.1500, 2000, 400, "Sableux", SiteStatus.CLOSED));
    }
}
