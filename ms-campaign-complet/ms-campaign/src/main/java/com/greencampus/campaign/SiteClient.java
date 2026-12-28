package com.greencampus.campaign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-site", url = "${ms-site.url:}")
public interface SiteClient {
    @GetMapping("/sites/{id}")
    SiteDto getSite(@PathVariable("id") Long id);

    // Contrat à valider avec le responsable de ms-site
    record SiteDto(Long id, int capacity, String status) {}
}
