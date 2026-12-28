package com.greencampus.site.repository;

import com.greencampus.site.model.Site;
import com.greencampus.site.model.SiteStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteRepository extends JpaRepository<Site, Long> {
    List<Site> findByStatus(SiteStatus status);
}
