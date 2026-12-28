package com.greencampus.reward.web;

import com.greencampus.reward.service.RewardService;
import com.greencampus.reward.web.dto.BadgeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Badges", description = "Badges obtenus par les benevoles")
@Validated
@RestController
@RequestMapping("/badges")
public class BadgeController {

    private final RewardService rewardService;

    public BadgeController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    /**
     * GET /badges/{volunteerId} : badges obtenus par un benevole (liste vide si aucun).
     */
    @Operation(summary = "Lister les badges d'un benevole")
    @GetMapping("/{volunteerId}")
    public List<BadgeResponse> getBadges(
            @Parameter(description = "Identifiant du benevole", example = "1")
            @PathVariable @Positive Long volunteerId) {
        return rewardService.getBadges(volunteerId);
    }
}
