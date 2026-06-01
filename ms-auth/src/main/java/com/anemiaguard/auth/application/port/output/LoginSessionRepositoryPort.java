package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.LoginSession;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface LoginSessionRepositoryPort {

    void save(LoginSession session);

    List<LoginSession> findByUserIdBetween(Long userId, OffsetDateTime from, OffsetDateTime to);

    Optional<LoginSession> findLastByUserId(Long userId);

    List<LoginSession> findAllBetween(OffsetDateTime from, OffsetDateTime to);
}
