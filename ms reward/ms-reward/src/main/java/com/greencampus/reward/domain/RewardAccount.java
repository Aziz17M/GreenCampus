package com.greencampus.reward.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Compte de recompenses d'un benevole (un compte par benevole).
 */
@Entity
@Table(name = "reward_accounts",
        uniqueConstraints = @UniqueConstraint(name = "uk_reward_account_volunteer", columnNames = "volunteer_id"))
public class RewardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "volunteer_id", nullable = false, unique = true)
    private Long volunteerId;

    @Column(name = "total_points", nullable = false)
    private long totalPoints;

    @Column(name = "total_trees", nullable = false)
    private long totalTrees;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RewardAccount() {
        // requis par JPA
    }

    public RewardAccount(Long volunteerId) {
        this.volunteerId = volunteerId;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * Ajoute une plantation au cumul du benevole.
     */
    public void recordPlanting(int trees, long points) {
        this.totalTrees += trees;
        this.totalPoints += points;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getVolunteerId() {
        return volunteerId;
    }

    public long getTotalPoints() {
        return totalPoints;
    }

    public long getTotalTrees() {
        return totalTrees;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
