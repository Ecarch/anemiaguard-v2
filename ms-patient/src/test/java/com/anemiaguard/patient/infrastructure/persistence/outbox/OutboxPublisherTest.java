package com.anemiaguard.patient.infrastructure.persistence.outbox;

import com.anemiaguard.patient.infrastructure.messaging.RedisStreamPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock OutboxRepository repo;
    @Mock RedisStreamPublisher streamPublisher;
    @Spy ObjectMapper objectMapper;
    @InjectMocks OutboxPublisher publisher;

    @Test
    void publishPending_marcaPublishedAt_trasPulicarEnRedis() {
        var event = new OutboxEvent();
        event.setAggregateType("Visit");
        event.setAggregateId(UUID.randomUUID());
        event.setEventType("ANALIZAR_CONJUNTIVA");
        event.setPayload("{\"visitId\":\"" + UUID.randomUUID() + "\"}");

        when(repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of(event));
        when(streamPublisher.publish(eq("ia.jobs"), any(Map.class)))
                .thenReturn(null); // RecordId doesn't matter here

        publisher.publishPending();

        assertThat(event.getPublishedAt()).isNotNull();
        verify(repo).save(event);
    }

    @Test
    void publishPending_quejaRedis_eventoQuedaUnpublished() {
        var event = new OutboxEvent();
        event.setAggregateType("Visit");
        event.setAggregateId(UUID.randomUUID());
        event.setEventType("ANALIZAR_CONJUNTIVA");
        event.setPayload("{\"visitId\":\"" + UUID.randomUUID() + "\"}");

        when(repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of(event));
        when(streamPublisher.publish(any(), any()))
                .thenThrow(new RuntimeException("Redis connection refused"));

        publisher.publishPending();

        assertThat(event.getPublishedAt()).isNull();
        verify(repo, never()).save(any());
    }

    @Test
    void publishPending_sinEventosPendientes_noInteractuaConRedis() {
        when(repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of());

        publisher.publishPending();

        verify(streamPublisher, never()).publish(any(), any());
        verify(repo, never()).save(any());
    }
}
