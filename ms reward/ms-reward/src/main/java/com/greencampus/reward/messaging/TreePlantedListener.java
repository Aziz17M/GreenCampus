package com.greencampus.reward.messaging;

import com.greencampus.reward.service.RewardService;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Consommateur de l'evenement TreePlanted (publie par ms-campaign).
 * En cas d'echec technique (ex. base indisponible), l'exception remonte au DefaultErrorHandler
 * qui retente le message. Les messages illisibles ou invalides sont journalises puis ignores.
 */
@Component
public class TreePlantedListener {

    private static final Logger log = LoggerFactory.getLogger(TreePlantedListener.class);

    private final RewardService rewardService;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public TreePlantedListener(RewardService rewardService, ObjectMapper objectMapper, MeterRegistry meterRegistry) {
        this.rewardService = rewardService;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    @KafkaListener(
            topics = "${greencampus.kafka.tree-planted-topic:tree-planted}",
            groupId = "${spring.kafka.consumer.group-id:ms-reward}")
    public void onTreePlanted(ConsumerRecord<String, String> record) {
        String offsetKey = record.topic() + ":" + record.partition() + ":" + record.offset();
        String payload = record.value();

        if (payload == null || payload.isBlank()) {
            reject("payload vide", offsetKey, payload);
            return;
        }

        TreePlantedEvent event;
        try {
            event = objectMapper.readValue(payload, TreePlantedEvent.class);
        } catch (Exception ex) {
            meterRegistry.counter("greencampus.reward.events", "result", "invalid").increment();
            log.error("Message TreePlanted illisible, ignore ({}): payload={}", offsetKey, payload, ex);
            return;
        }

        if (!isValid(event)) {
            reject("champs obligatoires manquants ou invalides", offsetKey, payload);
            return;
        }

        // Cle d'idempotence : eventId fourni par l'emetteur, sinon position Kafka du message.
        String eventKey = (event.eventId() != null && !event.eventId().isBlank())
                ? "id:" + event.eventId().trim()
                : offsetKey;

        rewardService.handleTreePlanted(event, eventKey);
    }

    private boolean isValid(TreePlantedEvent event) {
        return event != null
                && event.volunteerId() != null && event.volunteerId() > 0
                && event.campaignId() != null && event.campaignId() > 0
                && event.treesPlanted() != null && event.treesPlanted() > 0;
    }

    private void reject(String reason, String offsetKey, String payload) {
        meterRegistry.counter("greencampus.reward.events", "result", "invalid").increment();
        log.error("Message TreePlanted invalide ignore ({}): {} - payload={}", offsetKey, reason, payload);
    }
}
