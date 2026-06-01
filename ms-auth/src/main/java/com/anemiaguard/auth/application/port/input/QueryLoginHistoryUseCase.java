package com.anemiaguard.auth.application.port.input;

import com.anemiaguard.auth.domain.model.LoginSession;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface QueryLoginHistoryUseCase {

    List<LoginSession> getLoginHistory(Long userId, OffsetDateTime from, OffsetDateTime to);

    Optional<LoginSession> getLastLogin(Long userId);
}
