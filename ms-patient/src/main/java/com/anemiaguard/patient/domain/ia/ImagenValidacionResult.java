package com.anemiaguard.patient.domain.ia;

import java.util.List;

public record ImagenValidacionResult(
        boolean valid,
        double score,
        List<String> failedReasons,
        boolean pendiente
) {
    public static ImagenValidacionResult enPendiente() {
        return new ImagenValidacionResult(false, 0.0, List.of(), true);
    }

    public static ImagenValidacionResult of(boolean valid, double score, List<String> failedReasons) {
        return new ImagenValidacionResult(valid, score, failedReasons, false);
    }
}
