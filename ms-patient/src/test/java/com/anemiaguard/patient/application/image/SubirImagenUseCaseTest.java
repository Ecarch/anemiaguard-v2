package com.anemiaguard.patient.application.image;

import com.anemiaguard.patient.application.port.IaService;
import com.anemiaguard.patient.application.port.ImageStorage;
import com.anemiaguard.patient.domain.ia.ConjunctivaImage;
import com.anemiaguard.patient.domain.ia.ImagenValidacionResult;
import com.anemiaguard.patient.infrastructure.persistence.ia.ConjunctivaImageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubirImagenUseCaseTest {

    @Mock ConjunctivaImageRepository imageRepo;
    @Mock IaService iaService;
    @Mock ImageStorage imageStorage;
    @InjectMocks SubirImagenUseCase useCase;

    @Test
    void imagenValida_guardaConIsValidTrue() {
        var visitId = UUID.randomUUID();
        when(imageStorage.store(any(), anyString())).thenReturn("/storage/abc.jpg");
        when(iaService.validarImagen(any(), any()))
                .thenReturn(ImagenValidacionResult.of(true, 0.95, List.of()));
        when(imageRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        useCase.execute(visitId, "test-image-bytes".getBytes(), "test.jpg");

        var captor = ArgumentCaptor.forClass(ConjunctivaImage.class);
        verify(imageRepo).save(captor.capture());
        assertThat(captor.getValue().getIsValid()).isTrue();
        assertThat(captor.getValue().getCaptureQualityScore().doubleValue()).isEqualTo(0.95);
    }

    @Test
    void iaEnPendiente_guardaConNullQuality() {
        var visitId = UUID.randomUUID();
        when(imageStorage.store(any(), anyString())).thenReturn("/storage/abc.jpg");
        when(iaService.validarImagen(any(), any()))
                .thenReturn(ImagenValidacionResult.enPendiente());
        when(imageRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        useCase.execute(visitId, "test-image-bytes".getBytes(), "test.jpg");

        var captor = ArgumentCaptor.forClass(ConjunctivaImage.class);
        verify(imageRepo).save(captor.capture());
        assertThat(captor.getValue().getCaptureQualityScore()).isNull();
        assertThat(captor.getValue().getIsValid()).isNull();
    }
}
