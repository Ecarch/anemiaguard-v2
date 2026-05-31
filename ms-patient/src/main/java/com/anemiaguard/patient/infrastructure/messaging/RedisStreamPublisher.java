package com.anemiaguard.patient.infrastructure.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class RedisStreamPublisher {

    private final StringRedisTemplate redisTemplate;

    public RecordId publish(String stream, Map<String, String> fields) {
        return redisTemplate.opsForStream().add(stream, fields);
    }
}
