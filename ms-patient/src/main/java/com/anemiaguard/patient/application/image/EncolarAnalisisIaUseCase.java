package com.anemiaguard.patient.application.image;

import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxEvent;
import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class EncolarAnalisisIaUseCase {

    private final OutboxRepository outboxRepo;

    public void execute(UUID visitId) {
        String payload = "{\"visitId\":\"" + visitId + "\"}";
        outboxRepo.save(OutboxEvent.of("Visit", visitId, "ANALIZAR_CONJUNTIVA", payload));
    }
}
