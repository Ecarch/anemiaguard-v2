package com.anemiaguard.patient.infrastructure.messaging;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IaResultConsumer {

    private static final String STREAM   = "ia.results";
    private static final String GROUP    = "java-consumers";
    private static final String CONSUMER = "ms-patient-1";

    private final StringRedisTemplate redis;
    private final IaRecordProcessor recordProcessor;

    @PostConstruct
    void ensureConsumerGroup() {
        try {
            redis.opsForStream().createGroup(STREAM, ReadOffset.from("0"), GROUP);
        } catch (Exception e) {
            log.debug("Consumer group already exists or stream not yet created: {}", e.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${scheduling.ia-result-delay-ms:1000}")
    @SuppressWarnings("unchecked")
    public void consume() {
        try {
            var raw = redis.opsForStream()
                    .read(Consumer.from(GROUP, CONSUMER),
                            StreamReadOptions.empty().count(10),
                            StreamOffset.create(STREAM, ReadOffset.lastConsumed()));

            if (raw == null || raw.isEmpty()) return;

            List<MapRecord<String, String, String>> records = (List<MapRecord<String, String, String>>) (List<?>) raw;

            for (MapRecord<String, String, String> record : records) {
                recordProcessor.processRecord(record, STREAM, GROUP);
            }
        } catch (Exception e) {
            log.warn("Error leyendo ia.results stream: {}", e.getMessage());
        }
    }
}
