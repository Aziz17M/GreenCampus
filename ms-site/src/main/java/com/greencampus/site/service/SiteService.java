package com.greencampus.site.service;

import com.greencampus.site.dto.SiteRequest;
import com.greencampus.site.exception.ApiException;
import com.greencampus.site.model.Site;
import com.greencampus.site.model.SiteStatus;
import com.greencampus.site.repository.SiteRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SiteService {
    private final SiteRepository sites;

    public SiteService(SiteRepository sites) { this.sites = sites; }

    public Site create(SiteRequest r) {
        return sites.save(new Site(r.name(), r.latitude(), r.longitude(), r.areaSqm(), r.capacity(), r.soilType()));
    }

    public List<Site> findAll(Boolean available) {
        if (available == null) return sites.findAll();
        return sites.findByStatus(available ? SiteStatus.AVAILABLE : SiteStatus.CLOSED);
    }

    public Site find(Long id) {
        return sites.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Site introuvable"));
    }

    @Transactional
    public Site changeStatus(Long id, SiteStatus status) {
        Site site = find(id);
        site.setStatus(status);
        return sites.save(site);
    }
}
