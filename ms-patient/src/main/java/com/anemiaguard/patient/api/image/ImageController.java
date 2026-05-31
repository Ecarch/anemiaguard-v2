package com.anemiaguard.patient.api.image;

import com.anemiaguard.patient.api.image.dto.ImagenUploadResponse;
import com.anemiaguard.patient.application.image.EncolarAnalisisIaUseCase;
import com.anemiaguard.patient.application.image.SubirImagenUseCase;
import com.anemiaguard.patient.domain.ia.ConjunctivaImage;
import com.anemiaguard.patient.domain.shared.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/visitas")
@RequiredArgsConstructor
public class ImageController {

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

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new DomainException("imagen.read-error", "Error al leer el archivo: " + e.getMessage());
        }

        ConjunctivaImage image = subirImagen.execute(id, bytes, file.getOriginalFilename());
        encolar.execute(id);

        return ResponseEntity.status(HttpStatus.CREATED).body(new ImagenUploadResponse(
                image.getId(),
                Boolean.TRUE.equals(image.getIsValid()),
                image.getCaptureQualityScore() != null
                        ? image.getCaptureQualityScore().doubleValue() : 0.0,
                true
        ));
    }
}
