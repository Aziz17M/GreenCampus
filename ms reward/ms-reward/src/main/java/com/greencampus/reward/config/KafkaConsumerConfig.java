package com.greencampus.reward.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Configuration du traitement des erreurs cote consommateur Kafka.
 * En cas d'echec transitoire (ex. base indisponible), le message est retente 3 fois
 * avec un backoff de 1 seconde, puis abandonne avec un log (le message suivant passe).
 */
@Configuration
public class KafkaConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                (record, ex) -> log.error("Traitement definitivement en echec apres relances pour {} - partition {} - offset {}",
                        record.topic(), record.partition(), record.offset(), ex),
                new FixedBackOff(1000L, 3));
        handler.setCommitRecovered(true);
        return handler;
    }
}
