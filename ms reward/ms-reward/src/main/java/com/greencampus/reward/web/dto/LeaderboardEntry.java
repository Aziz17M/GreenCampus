package com.greencampus.reward.web.dto;

public record LeaderboardEntry(int rank, Long volunteerId, long totalPoints, long totalTrees) {
}
