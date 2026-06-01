package com.anemiaguard.person.application.service;

import com.anemiaguard.person.application.port.input.PersonCreateCommand;
import com.anemiaguard.person.application.port.input.PersonUpdateCommand;
import com.anemiaguard.person.application.port.output.PersonRepositoryPort;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Gender;
import com.anemiaguard.person.domain.model.Person;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonServiceTest {

    @Mock PersonRepositoryPort personRepository;
    @InjectMocks PersonService personService;

    private static final Person SAMPLE = new Person(
            1L, null,
            DocumentType.DNI, "12345678",
            "Carlos", "Ramirez", "Torres",
            LocalDate.of(1990, 5, 15), Gender.MALE, "987654321",
            "PE", null, OffsetDateTime.now());

    private static final Person PARTIAL = new Person(
            2L, 10L,
            null, null,
            "Maria", null, null,
            null, null, null, null, null, OffsetDateTime.now());

    // ─── create ────────────────────────────────────────────────────────────────

    @Test
    void create_withNewDocument_savesAndReturnsPerson() {
        when(personRepository.existsByDocument(DocumentType.DNI, "12345678")).thenReturn(false);
        when(personRepository.save(any())).thenReturn(SAMPLE);

        PersonCreateCommand cmd = new PersonCreateCommand(
                DocumentType.DNI, "12345678", "Carlos", "Ramirez", "Torres",
                LocalDate.of(1990, 5, 15), Gender.MALE, "987654321", "PE", null);

        Person result = personService.create(cmd);

        assertThat(result.documentNumber()).isEqualTo("12345678");
        assertThat(result.fullName()).isEqualTo("Ramirez Torres, Carlos");
        assertThat(result.countryCode()).isEqualTo("PE");
        verify(personRepository).save(any());
    }

    @Test
    void create_withNullDocument_skipsUniquenessCheck() {
        when(personRepository.save(any())).thenReturn(PARTIAL);

        PersonCreateCommand cmd = new PersonCreateCommand(
                null, null, "Maria", null, null,
                null, null, null, null, null);

        personService.create(cmd);

        verify(personRepository, never()).existsByDocument(any(), any());
        verify(personRepository).save(any());
    }

    @Test
    void create_withExistingDocument_throwsConflict() {
        when(personRepository.existsByDocument(DocumentType.DNI, "12345678")).thenReturn(true);

        PersonCreateCommand cmd = new PersonCreateCommand(
                DocumentType.DNI, "12345678", "Carlos", "Ramirez", "Torres",
                LocalDate.of(1990, 5, 15), Gender.MALE, null, "PE", null);

        assertThatThrownBy(() -> personService.create(cmd))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(personRepository, never()).save(any());
    }

    // ─── getById ───────────────────────────────────────────────────────────────

    @Test
    void getById_withExistingId_returnsPerson() {
        when(personRepository.findById(1L)).thenReturn(Optional.of(SAMPLE));

        assertThat(personService.getById(1L).id()).isEqualTo(1L);
    }

    @Test
    void getById_withUnknownId_throwsNotFound() {
        when(personRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> personService.getById(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ─── getByDocument ─────────────────────────────────────────────────────────

    @Test
    void getByDocument_withExistingDocument_returnsPerson() {
        when(personRepository.findByDocument(DocumentType.DNI, "12345678"))
                .thenReturn(Optional.of(SAMPLE));

        assertThat(personService.getByDocument(DocumentType.DNI, "12345678").documentNumber())
                .isEqualTo("12345678");
    }

    @Test
    void getByDocument_withUnknownDocument_throwsNotFound() {
        when(personRepository.findByDocument(DocumentType.DNI, "00000000"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> personService.getByDocument(DocumentType.DNI, "00000000"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ─── update ────────────────────────────────────────────────────────────────

    @Test
    void update_withExistingId_updatesFields() {
        Person updated = new Person(1L, null,
                DocumentType.DNI, "12345678",
                "Carlos Alberto", "Ramirez", "Torres",
                LocalDate.of(1990, 5, 15), Gender.MALE, "987654321",
                "PE", null, SAMPLE.createdAt());

        when(personRepository.findById(1L)).thenReturn(Optional.of(SAMPLE));
        when(personRepository.save(any())).thenReturn(updated);

        PersonUpdateCommand cmd = new PersonUpdateCommand(
                "Carlos Alberto", "Ramirez", "Torres",
                LocalDate.of(1990, 5, 15), Gender.MALE, "987654321", "PE", null);

        assertThat(personService.update(1L, cmd).firstName()).isEqualTo("Carlos Alberto");
    }

    // ─── linkUser ──────────────────────────────────────────────────────────────

    @Test
    void linkUser_withValidIds_setsUserId() {
        Person linked = SAMPLE.withUserId(42L);

        when(personRepository.findById(1L)).thenReturn(Optional.of(SAMPLE));
        when(personRepository.save(any())).thenReturn(linked);

        assertThat(personService.linkUser(1L, 42L).userId()).isEqualTo(42L);
        verify(personRepository).save(argThat(p -> Long.valueOf(42L).equals(p.userId())));
    }

    @Test
    void linkUser_withUnknownPersonId_throwsNotFound() {
        when(personRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> personService.linkUser(99L, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ─── fullName ──────────────────────────────────────────────────────────────

    @Test
    void fullName_withAllSurnames_returnsReniecFormat() {
        assertThat(SAMPLE.fullName()).isEqualTo("Ramirez Torres, Carlos");
    }

    @Test
    void fullName_withNoSurnames_returnsFirstNameOnly() {
        assertThat(PARTIAL.fullName()).isEqualTo("Maria");
    }
}
