package com.anemiaguard.patient.api.image;

import com.anemiaguard.patient.application.image.EncolarAnalisisIaUseCase;
import com.anemiaguard.patient.application.image.SubirImagenResult;
import com.anemiaguard.patient.application.image.SubirImagenUseCase;
import com.anemiaguard.patient.domain.ia.ConjunctivaImage;
import com.anemiaguard.patient.domain.shared.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageControllerTest {

    @Mock SubirImagenUseCase subirImagen;
    @Mock EncolarAnalisisIaUseCase encolar;
    @InjectMocks ImageController controller;

    private MockMultipartFile jpegFile(long size) {
        byte[] content = new byte[(int) Math.min(size, Integer.MAX_VALUE)];
        return new MockMultipartFile("file", "photo.jpg", "image/jpeg", content);
    }

    @Test
    void archivoValido_procesaYRetornaCreated() {
        UUID visitId = UUID.randomUUID();
        ConjunctivaImage image = mock(ConjunctivaImage.class);
        when(image.getId()).thenReturn(UUID.randomUUID());
        when(image.getIsValid()).thenReturn(true);
        when(image.getCaptureQualityScore()).thenReturn(java.math.BigDecimal.valueOf(0.90));
        when(subirImagen.execute(any(), any(), anyString()))
                .thenReturn(new SubirImagenResult(image, List.of()));

        var response = controller.subirImagen(visitId, jpegFile(100_000));

        assertThat(response.getStatusCodeValue()).isEqualTo(201);
        verify(encolar).execute(visitId);
    }

    @Test
    void archivoVacio_lanzaDomainException() {
        UUID visitId = UUID.randomUUID();
        MockMultipartFile empty = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[0]);

        assertThatThrownBy(() -> controller.subirImagen(visitId, empty))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("vacío");
    }

    @Test
    void archivoSuperaTamanio_lanzaDomainException() {
        UUID visitId = UUID.randomUUID();
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", big);

        assertThatThrownBy(() -> controller.subirImagen(visitId, file))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("5 MB");
    }

    @Test
    void tipoMimeInvalido_lanzaDomainException() {
        UUID visitId = UUID.randomUUID();
        MockMultipartFile pdf = new MockMultipartFile("file", "doc.pdf", "application/pdf",
                new byte[]{1, 2, 3});

        assertThatThrownBy(() -> controller.subirImagen(visitId, pdf))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("JPEG, PNG, WebP");
    }

    @Test
    void tipoMimeNull_lanzaDomainException() {
        UUID visitId = UUID.randomUUID();
        MockMultipartFile noType = new MockMultipartFile("file", "photo.jpg", null,
                new byte[]{1, 2, 3});

        assertThatThrownBy(() -> controller.subirImagen(visitId, noType))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("JPEG, PNG, WebP");
    }

    @Test
    void tipoMimePng_esPermitido() {
        UUID visitId = UUID.randomUUID();
        ConjunctivaImage image = mock(ConjunctivaImage.class);
        when(image.getId()).thenReturn(UUID.randomUUID());
        when(image.getIsValid()).thenReturn(false);
        when(image.getCaptureQualityScore()).thenReturn(null);
        when(subirImagen.execute(any(), any(), anyString()))
                .thenReturn(new SubirImagenResult(image, List.of("blur")));

        MockMultipartFile png = new MockMultipartFile("file", "photo.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47});

        var response = controller.subirImagen(visitId, png);

        assertThat(response.getStatusCodeValue()).isEqualTo(201);
    }
}
