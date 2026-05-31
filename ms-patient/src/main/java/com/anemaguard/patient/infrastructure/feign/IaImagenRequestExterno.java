package com.anemaguard.patient.infrastructure.feign;

import com.fasterxml.jackson.annotation.JsonProperty;

public record IaImagenRequestExterno(
        @JsonProperty("visit_id") String visitId,
        @JsonProperty("storage_path") String storagePath
) {}
