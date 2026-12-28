package com.greencampus.reward.web.dto;

import java.util.List;

/**
 * Etat des recompenses d'un benevole. Un benevole sans plantation renvoie des compteurs a zero.
 */
public record RewardResponse(Long volunteerId, long totalPoints, long totalTrees, List<BadgeResponse> badges) {
}
