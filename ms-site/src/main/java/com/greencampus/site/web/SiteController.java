package com.greencampus.site.web;

import com.greencampus.site.dto.SiteRequest;
import com.greencampus.site.dto.StatusRequest;
import com.greencampus.site.model.Site;
import com.greencampus.site.service.SiteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/sites")
public class SiteController {
    private final SiteService service;

    public SiteController(SiteService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Site create(@Valid @RequestBody SiteRequest r) {
        return service.create(r);
    }

    @GetMapping
    public List<Site> findAll(@RequestParam(required = false) Boolean available) {
        return service.findAll(available);
    }

    @GetMapping("/{id}")
    public Site find(@PathVariable("id") Long id) {
        return service.find(id);
    }

    @PutMapping("/{id}/status")
    public Site changeStatus(@PathVariable("id") Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }
}
