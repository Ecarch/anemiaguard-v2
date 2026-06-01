package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.input.QueryLoginHistoryUseCase;
import com.anemiaguard.auth.application.port.output.LoginSessionRepositoryPort;
import com.anemiaguard.auth.domain.model.LoginSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoginHistoryService implements QueryLoginHistoryUseCase {

    private final LoginSessionRepositoryPort loginSessionRepository;

    @Override
    public List<LoginSession> getLoginHistory(Long userId, OffsetDateTime from, OffsetDateTime to) {
        return loginSessionRepository.findByUserIdBetween(userId, from, to);
    }

    @Override
    public Optional<LoginSession> getLastLogin(Long userId) {
        return loginSessionRepository.findLastByUserId(userId);
    }
}
