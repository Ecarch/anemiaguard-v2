package com.anemaguard.patient.application.image;

import com.anemaguard.patient.application.port.IaService;
import com.anemaguard.patient.application.port.ImageStorage;
import com.anemaguard.patient.domain.ia.ConjunctivaImage;
import com.anemaguard.patient.domain.ia.ImagenValidacionResult;
import com.anemaguard.patient.infrastructure.persistence.ia.ConjunctivaImageRepository;
import com.anemaguard.patient.shared.hash.HashUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubirImagenUseCase {

    private final ConjunctivaImageRepository imageRepo;
    private final IaService iaService;
    private final ImageStorage imageStorage;

    public ConjunctivaImage execute(UUID visitId, byte[] imageBytes, String originalFilename) {
        String filenameHash = HashUtils.sha256Hex(imageBytes);

        // Store to disk (or S3 — swappable via ImageStorage port)
        String storagePath = imageStorage.store(imageBytes, filenameHash);

        // Sync validation by Python IA
        ImagenValidacionResult validacion = iaService.validarImagen(visitId, storagePath);

        ConjunctivaImage image = ConjunctivaImage.builder()
                .visitId(visitId)
                .filenameHash(filenameHash)
                .storagePath(storagePath)
                .captureQualityScore(validacion.pendiente() ? null
                        : BigDecimal.valueOf(validacion.score()))
                .isValid(validacion.pendiente() ? null : validacion.valid())
                .build();

        return imageRepo.save(image);
    }
}
