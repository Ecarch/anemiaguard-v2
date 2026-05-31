package com.anemiaguard.patient.infrastructure.messaging;

import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.ia.event.RiskClassifiedEvent;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class IaRecordProcessor {

    private final VisitRepository visitRepo;
    private final RiskClassificationRepository riskRepo;
    private final ApplicationEventPublisher events;
    private final StringRedisTemplate redis;

    @Transactional
    public void processRecord(MapRecord<String, String, String> record,
                               String stream, String group) {
        try {
            UUID visitId = UUID.fromString(record.getValue().get("visitId"));
            String riskStr = record.getValue().get("riskLevel");

            visitRepo.updateStatus(visitId, VisitStatus.COMPLETADO);

            if (riskStr != null) {
                RiskLevel risk = RiskLevel.valueOf(riskStr.toUpperCase());
                if (risk.requiereDerivacion()) {
                    riskRepo.findByVisitId(visitId).ifPresent(rc ->
                            events.publishEvent(new RiskClassifiedEvent(
                                    visitId, rc.getId(), risk)));
                }
            }

            redis.opsForStream().acknowledge(stream, group, record.getId());
        } catch (Exception e) {
            log.error("Error procesando ia.results record {}: {}", record.getId(), e.getMessage(), e);
            throw new RuntimeException("Error processing ia.results record " + record.getId(), e);
        }
    }
}
