package com.anemiaguard.patient.api.image;

import com.anemiaguard.patient.api.image.dto.ImagenUploadResponse;
import com.anemiaguard.patient.application.image.EncolarAnalisisIaUseCase;
import com.anemiaguard.patient.application.image.SubirImagenResult;
import com.anemiaguard.patient.application.image.SubirImagenUseCase;
import com.anemiaguard.patient.domain.shared.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/visitas")
@RequiredArgsConstructor
public class ImageController {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    private final SubirImagenUseCase subirImagen;
    private final EncolarAnalisisIaUseCase encolar;

    @PostMapping(value = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PROMOTOR')")
    public ResponseEntity<ImagenUploadResponse> subirImagen(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            throw new DomainException("imagen.empty", "El archivo de imagen está vacío");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new DomainException("imagen.too-large",
                    "El archivo supera el tamaño máximo permitido de 5 MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new DomainException("imagen.invalid-type",
                    "Tipo de archivo no permitido. Solo se aceptan: JPEG, PNG, WebP");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new DomainException("imagen.read-error", "Error al leer el archivo: " + e.getMessage());
        }

        SubirImagenResult result = subirImagen.execute(id, bytes, file.getOriginalFilename());
        encolar.execute(id);

        return ResponseEntity.status(HttpStatus.CREATED).body(new ImagenUploadResponse(
                result.image().getId(),
                Boolean.TRUE.equals(result.image().getIsValid()),
                result.image().getCaptureQualityScore() != null
                        ? result.image().getCaptureQualityScore().doubleValue() : 0.0,
                true,
                result.failedReasons()
        ));
    }
}
