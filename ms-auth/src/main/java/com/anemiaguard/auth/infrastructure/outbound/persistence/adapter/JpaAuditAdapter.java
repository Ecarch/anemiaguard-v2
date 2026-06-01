package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.AuditPort;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.AuditLogJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.AuditLogJpaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class JpaAuditAdapter implements AuditPort {

    private final AuditLogJpaRepository repository;
    private final ObjectMapper objectMapper;

    @Override
    public void log(String action, String entity, Long entityId, Long actorId,
                    String actorEmail, String ipAddress, Object oldValues, Object newValues) {
        AuditLogJpaEntity entry = new AuditLogJpaEntity();
        entry.setAction(action);
        entry.setEntity(entity);
        entry.setEntityId(entityId);
        entry.setActorId(actorId);
        entry.setActorEmail(actorEmail);
        entry.setIpAddress(ipAddress);
        entry.setOldValues(toJson(oldValues));
        entry.setNewValues(toJson(newValues));
        entry.setOccurredAt(OffsetDateTime.now());
        repository.save(entry);
    }

    private String toJson(Object value) {
        if (value == null) return null;
        if (value instanceof String s) return s;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Could not serialize audit value: {}", e.getMessage());
            return value.toString();
        }
    }
}
