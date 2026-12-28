package com.greencampus.reward.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Marqueur des evenements Kafka deja traites, pour garantir l'idempotence de la consommation.
 */
@Entity
@Table(name = "processed_events")
public class ProcessedEvent {

    @Id
    @Column(name = "event_key", nullable = false, length = 255)
    private String eventKey;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedEvent() {
        // requis par JPA
    }

    public ProcessedEvent(String eventKey, Instant processedAt) {
        this.eventKey = eventKey;
        this.processedAt = processedAt;
    }

    public String getEventKey() {
        return eventKey;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
