package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.SyncBatchRequest;
import com.anemiaguard.patient.api.visit.dto.SyncBatchResponse;
import com.anemiaguard.patient.api.visit.dto.SyncVisitaItem;
import com.anemiaguard.patient.domain.shared.DuplicateSyncUuidException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SincronizarBatchUseCaseTest {

    @Mock SyncItemService syncItemService;
    @InjectMocks SincronizarBatchUseCase useCase;

    private SyncVisitaItem item(UUID syncUuid) {
        return new SyncVisitaItem(syncUuid, UUID.randomUUID(), LocalDate.now(),
                null, null, null, null);
    }

    @Test
    void execute_todosExitosos_retornaCreated() {
        var promotorId = UUID.randomUUID();
        var items = List.of(item(UUID.randomUUID()), item(UUID.randomUUID()));
        doNothing().when(syncItemService).processItem(any(), eq(promotorId));

        SyncBatchResponse result = useCase.execute(new SyncBatchRequest(items), promotorId);

        assertThat(result.created()).isEqualTo(2);
        assertThat(result.errors()).isEmpty();
    }

    @Test
    void execute_itemDuplicado_registraErrorSinRollbackOtros() {
        var promotorId = UUID.randomUUID();
        var uuid1 = UUID.randomUUID();
        var uuid2 = UUID.randomUUID();
        var item1 = item(uuid1);
        var item2 = item(uuid2);

        doNothing().when(syncItemService).processItem(eq(item1), eq(promotorId));
        doThrow(new DuplicateSyncUuidException(uuid2))
                .when(syncItemService).processItem(eq(item2), eq(promotorId));

        SyncBatchResponse result = useCase.execute(new SyncBatchRequest(List.of(item1, item2)), promotorId);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0).syncUuid()).isEqualTo(uuid2.toString());
        // item1 was committed independently — no rollback
        verify(syncItemService).processItem(eq(item1), eq(promotorId));
    }

    @Test
    void execute_errorGeneral_continuaConSiguienteItem() {
        var promotorId = UUID.randomUUID();
        var item1 = item(UUID.randomUUID());
        var item2 = item(UUID.randomUUID());

        doThrow(new RuntimeException("DB error")).when(syncItemService).processItem(eq(item1), any());
        doNothing().when(syncItemService).processItem(eq(item2), any());

        SyncBatchResponse result = useCase.execute(new SyncBatchRequest(List.of(item1, item2)), promotorId);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.errors()).hasSize(1);
    }
}
