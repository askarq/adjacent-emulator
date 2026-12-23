package com.emulator.adjacent.service;

import com.emulator.adjacent.config.RoutingConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class KafkaConsumerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final KafkaProducerService producerService;
    private final ObjectMapper objectMapper;
    private final RoutingConfig routingConfig;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final String topicIn;
    private final String topicOut;
    private final String topicRs;

    public KafkaConsumerService(
            KafkaProducerService producerService,
            ObjectMapper objectMapper,
            RoutingConfig routingConfig,
            @Value("${app.kafka.topic-in}") String topicIn,
            @Value("${app.kafka.topic-out}") String topicOut,
            @Value("${app.kafka.topic-rs}") String topicRs) {
        this.producerService = producerService;
        this.objectMapper = objectMapper;
        this.routingConfig = routingConfig;
        this.topicIn = topicIn;
        this.topicOut = topicOut;
        this.topicRs = topicRs;
        log.info("outTransactions: {}, rsTransactions: {}, defaultTopic: {}, delayMs: {}",
                routingConfig.getOutTransactions(), routingConfig.getRsTransactions(),
                routingConfig.getDefaultTopic(), routingConfig.getDelayMs());
    }

    @KafkaListener(topics = "${app.kafka.topic-in}")
    public void onMessage(ConsumerRecord<String, String> record) {
        String key = record.key();
        String body = record.value();
        log.info("Received on IN topic: key={}, body={}", key, body);

        String transactionName = extractTransactionName(body);
        String targetTopic = resolveTargetTopic(transactionName);
        log.info("Routing transaction_name={} to topic={}", transactionName, targetTopic);

        long delayMs = routingConfig.getDelayMs();
        if (delayMs > 0) {
            scheduler.schedule(() -> {
                log.info("Producing after delay {}ms: key={}, topic={}", delayMs, key, targetTopic);
                producerService.send(targetTopic, key, body);
            }, delayMs, TimeUnit.MILLISECONDS);
        } else {
            producerService.send(targetTopic, key, body);
        }
    }

    private String extractTransactionName(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            Map<?, ?> map = objectMapper.readValue(body, Map.class);
            Object tn = map.get("transaction_name");
            return tn != null ? tn.toString() : null;
        } catch (Exception e) {
            log.warn("Failed to parse message body as JSON, will try as plain text: {}", body);
            return body;
        }
    }

    private String resolveTargetTopic(String transactionName) {
        if (transactionName == null) {
            return routingConfig.getDefaultTopic();
        }
        if (routingConfig.getRsTransactions().contains(transactionName)) {
            return topicRs;
        }
        if (routingConfig.getOutTransactions().contains(transactionName)) {
            return topicOut;
        }
        return routingConfig.getDefaultTopic();
    }
}