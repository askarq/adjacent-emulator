package com.emulator.adjacent.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
public class RoutingConfig {

    private volatile Set<String> outTransactions;
    private volatile Set<String> rsTransactions;
    private volatile String defaultTopic;
    private volatile long delayMs;

    public RoutingConfig(
            @Value("${app.routing.out-transactions:}") String outTransactionsRaw,
            @Value("${app.routing.rs-transactions:}") String rsTransactionsRaw,
            @Value("${app.routing.default-topic:TestTopicOut}") String defaultTopic,
            @Value("${app.routing.delay-ms:0}") long delayMs) {
        this.outTransactions = parseSet(outTransactionsRaw);
        this.rsTransactions = parseSet(rsTransactionsRaw);
        this.defaultTopic = defaultTopic;
        this.delayMs = delayMs;
    }

    private static Set<String> parseSet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Set.of(raw.split(","));
    }

    public Set<String> getOutTransactions() {
        return outTransactions;
    }

    public Set<String> getRsTransactions() {
        return rsTransactions;
    }

    public String getDefaultTopic() {
        return defaultTopic;
    }

    public long getDelayMs() {
        return delayMs;
    }

    public void update(String outTransactionsRaw, String rsTransactionsRaw, String defaultTopic, Long delayMs) {
        if (outTransactionsRaw != null) {
            this.outTransactions = parseSet(outTransactionsRaw);
        }
        if (rsTransactionsRaw != null) {
            this.rsTransactions = parseSet(rsTransactionsRaw);
        }
        if (defaultTopic != null) {
            this.defaultTopic = defaultTopic;
        }
        if (delayMs != null) {
            this.delayMs = delayMs;
        }
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("outTransactions", String.join(",", outTransactions));
        map.put("rsTransactions", String.join(",", rsTransactions));
        map.put("defaultTopic", defaultTopic);
        map.put("delayMs", delayMs);
        return map;
    }
}