package com.anemiaguard.patient.api.child.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record NinoContextoIaResponse(
        UUID ninoId,
        String codigoNino,
        String nombres,
        String apellidos,
        LocalDate fechaNacimiento,
        long edadMeses,
        String sexo,
        String ubigeoCodigo,
        String comunidad,

        String cuidadorNombre,
        String cuidadorRelacion,
        String cuidadorTelefono,

        List<VisitaContextoDto> visitas,
        int totalVisitas,
        LocalDate ultimaEvaluacion,

        List<DerivacionContextoDto> derivaciones,

        PrediccionHbDto prediccion
) {}
