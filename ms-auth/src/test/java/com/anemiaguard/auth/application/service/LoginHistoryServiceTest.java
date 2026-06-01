package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.output.LoginSessionRepositoryPort;
import com.anemiaguard.auth.domain.model.LoginSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginHistoryServiceTest {

    @Mock LoginSessionRepositoryPort loginSessionRepository;
    @InjectMocks LoginHistoryService loginHistoryService;

    private static final OffsetDateTime NOW  = OffsetDateTime.now();
    private static final OffsetDateTime WEEK = NOW.minusDays(7);

    private static final LoginSession SESSION = new LoginSession(
            1L, 10L, "user@example.com", "127.0.0.1", "Chrome 124", NOW);

    @Test
    void getLoginHistory_returnsSessionsInRange() {
        when(loginSessionRepository.findByUserIdBetween(10L, WEEK, NOW))
                .thenReturn(List.of(SESSION));

        List<LoginSession> result = loginHistoryService.getLoginHistory(10L, WEEK, NOW);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).ipAddress()).isEqualTo("127.0.0.1");
    }

    @Test
    void getLoginHistory_withNoResults_returnsEmptyList() {
        when(loginSessionRepository.findByUserIdBetween(99L, WEEK, NOW))
                .thenReturn(List.of());

        assertThat(loginHistoryService.getLoginHistory(99L, WEEK, NOW)).isEmpty();
    }

    @Test
    void getLastLogin_withExistingSession_returnsIt() {
        when(loginSessionRepository.findLastByUserId(10L)).thenReturn(Optional.of(SESSION));

        Optional<LoginSession> result = loginHistoryService.getLastLogin(10L);

        assertThat(result).isPresent();
        assertThat(result.get().userId()).isEqualTo(10L);
    }

    @Test
    void getLastLogin_withNoSessions_returnsEmpty() {
        when(loginSessionRepository.findLastByUserId(99L)).thenReturn(Optional.empty());

        assertThat(loginHistoryService.getLastLogin(99L)).isEmpty();
    }
}
