package com.greencampus.campaign;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TreePlantedPublisher {
    private static final Logger log = LoggerFactory.getLogger(TreePlantedPublisher.class);
    private final KafkaTemplate<Object, Object> kafka;
    private final MeterRegistry metrics;
    private final String topic;

    public TreePlantedPublisher(KafkaTemplate<Object, Object> kafka, MeterRegistry metrics,
                                @Value("${app.kafka.topic}") String topic) {
        this.kafka = kafka; this.metrics = metrics; this.topic = topic;
    }

    // Publication seulement après l'enregistrement en base
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(TreePlanted event) {
        metrics.counter("trees.planted").increment(event.treesPlanted());
        try {
            kafka.send(topic, String.valueOf(event.campaignId()), event).whenComplete((result, error) -> {
                if (error != null) log.error("Événement non publié : {}", event, error);
            });
        } catch (RuntimeException e) {
            log.error("Kafka indisponible, événement non publié : {}", event, e);
        }
    }
}
