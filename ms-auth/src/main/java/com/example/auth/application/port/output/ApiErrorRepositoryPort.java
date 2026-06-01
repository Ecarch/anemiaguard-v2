package com.example.auth.application.port.output;

import com.example.auth.domain.model.ApiErrorEvent;

import java.time.OffsetDateTime;
import java.util.List;

public interface ApiErrorRepositoryPort {

    void save(ApiErrorEvent event);

    List<ApiErrorEvent> findBetween(OffsetDateTime from, OffsetDateTime to);

    List<ApiErrorEvent> findByStatusCodeAndBetween(int statusCode, OffsetDateTime from, OffsetDateTime to);
}
