package com.greencampus.campaign;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/campaigns")
public class CampaignController {
    private final CampaignService service;

    public CampaignController(CampaignService service) { this.service = service; }

    record CampaignRequest(@NotBlank String title, @NotNull @FutureOrPresent LocalDate date,
                           @Positive int treeGoal, @Positive int maxPlaces, @NotNull Long siteId) {}
    record PlantingRequest(@NotNull Long volunteerId, @Positive int treesPlanted) {}
    record StatusRequest(@NotNull CampaignStatus status) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Campaign create(@Valid @RequestBody CampaignRequest r) {
        return service.create(r.title(), r.date(), r.treeGoal(), r.maxPlaces(), r.siteId());
    }

    @GetMapping
    List<Campaign> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    Campaign find(@PathVariable("id") Long id) { return service.find(id); }

    @PostMapping("/{id}/plantings")
    @ResponseStatus(HttpStatus.CREATED)
    Planting plant(@PathVariable("id") Long id, @Valid @RequestBody PlantingRequest r) {
        return service.plant(id, r.volunteerId(), r.treesPlanted());
    }

    @PutMapping("/{id}/status")
    Campaign changeStatus(@PathVariable("id") Long id, @Valid @RequestBody StatusRequest r) {
        return service.changeStatus(id, r.status());
    }
}
