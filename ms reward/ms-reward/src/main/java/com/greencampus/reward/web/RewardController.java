package com.greencampus.reward.web;

import com.greencampus.reward.service.RewardService;
import com.greencampus.reward.web.dto.LeaderboardEntry;
import com.greencampus.reward.web.dto.RewardResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Recompenses", description = "Points, badges et classement des benevoles")
@Validated
@RestController
@RequestMapping("/rewards")
public class RewardController {

    private final RewardService rewardService;

    public RewardController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    /**
     * GET /rewards/{volunteerId} : points, arbres et badges d'un benevole.
     * Renvoie des compteurs a zero si le benevole n'a encore aucune plantation.
     */
    @Operation(summary = "Consulter les recompenses d'un benevole",
            description = "Renvoie un etat a zero si le benevole n'a encore aucune plantation.")
    @GetMapping("/{volunteerId}")
    public RewardResponse getReward(
            @Parameter(description = "Identifiant du benevole", example = "1")
            @PathVariable @Positive Long volunteerId) {
        return rewardService.getReward(volunteerId);
    }

    /**
     * GET /rewards/leaderboard?limit=10 : classement des benevolves par points decroissants.
     */
    @Operation(summary = "Classement des benevoles",
            description = "Tri par points decroissants, puis arbres plantes, puis identifiant.")
    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> leaderboard(
            @Parameter(description = "Nombre maximum d'entrees (1 a 100)", example = "10")
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return rewardService.getLeaderboard(limit);
    }
}
