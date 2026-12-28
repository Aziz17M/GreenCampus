package com.greencampus.reward.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * Badge attribue a un benevole (un seul badge par couple benevole / code).
 */
@Entity
@Table(name = "badges",
        uniqueConstraints = @UniqueConstraint(name = "uk_badge_volunteer_code", columnNames = {"volunteer_id", "code"}))
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "volunteer_id", nullable = false)
    private Long volunteerId;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "threshold", nullable = false)
    private int threshold;

    @Column(name = "awarded_at", nullable = false)
    private Instant awardedAt;

    protected Badge() {
        // requis par JPA
    }

    public Badge(Long volunteerId, String code, String name, int threshold, Instant awardedAt) {
        this.volunteerId = volunteerId;
        this.code = code;
        this.name = name;
        this.threshold = threshold;
        this.awardedAt = awardedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getVolunteerId() {
        return volunteerId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getThreshold() {
        return threshold;
    }

    public Instant getAwardedAt() {
        return awardedAt;
    }
}
