package com.anemiaguard.patient.infrastructure.feign;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record IaImagenResponseExterno(
        @JsonProperty("valid") boolean valid,
        @JsonProperty("score") double score,
        @JsonProperty("failed_reasons") List<String> failedReasons
) {}
