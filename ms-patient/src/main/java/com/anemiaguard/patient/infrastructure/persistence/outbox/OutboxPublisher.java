package com.anemiaguard.patient.infrastructure.persistence.outbox;

import com.anemiaguard.patient.infrastructure.messaging.RedisStreamPublisher;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxRepository repo;
    private final RedisStreamPublisher streamPublisher;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${scheduling.outbox-delay-ms:1000}")
    @Transactional
    public void publishPending() {
        repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc().forEach(event -> {
            try {
                Map<String, String> fields = objectMapper.readValue(
                        event.getPayload(), new TypeReference<>() {});
                streamPublisher.publish("ia.jobs", fields);
                event.setPublishedAt(Instant.now());
                repo.save(event);
            } catch (Exception e) {
                log.error("Error publicando outbox event {}: {}", event.getId(), e.getMessage());
            }
        });
    }
}
