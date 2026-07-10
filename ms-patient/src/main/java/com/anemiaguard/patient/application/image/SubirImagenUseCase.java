package com.anemiaguard.patient.application.image;

import com.anemiaguard.patient.application.port.IaService;
import com.anemiaguard.patient.application.port.ImageStorage;
import com.anemiaguard.patient.domain.ia.ConjunctivaImage;
import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;
import com.anemiaguard.patient.infrastructure.persistence.ia.ConjunctivaImageRepository;
import com.anemiaguard.patient.shared.hash.HashUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubirImagenUseCase {

    private final ConjunctivaImageRepository imageRepo;
    private final IaService iaService;
    private final ImageStorage imageStorage;

    public SubirImagenResult execute(UUID visitId, byte[] imageBytes, String originalFilename) {
        String filenameHash = HashUtils.sha256Hex(imageBytes);

        String storagePath = imageStorage.store(imageBytes, filenameHash);

        ImagenValidacionResult validacion = iaService.validarImagen(visitId, storagePath);

        ConjunctivaImage image = ConjunctivaImage.builder()
                .visitId(visitId)
                .filenameHash(filenameHash)
                .storagePath(storagePath)
                .captureQualityScore(validacion.pendiente() ? null
                        : BigDecimal.valueOf(validacion.score()))
                .isValid(validacion.pendiente() ? null : validacion.valid())
                .build();

        imageRepo.save(image);

        List<String> failedReasons = validacion.pendiente()
                ? List.of()
                : validacion.failedReasons();

        return new SubirImagenResult(image, failedReasons);
    }
}
