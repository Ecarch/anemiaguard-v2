package com.anemiaguard.person.infrastructure.inbound.rest;

import com.anemiaguard.person.application.port.input.ManagePersonUseCase;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Gender;
import com.anemiaguard.person.domain.model.Person;
import com.anemiaguard.person.infrastructure.inbound.rest.dto.CreatePersonRequest;
import com.anemiaguard.person.infrastructure.inbound.rest.dto.UpdatePersonRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = PersonController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration.class
    }
)
class PersonControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ManagePersonUseCase personUseCase;
    @MockBean com.anemiaguard.auth.application.port.output.ApiErrorRepositoryPort apiErrorRepository;
    @MockBean com.anemiaguard.auth.application.port.output.TokenPort tokenPort;

    private static final Person SAMPLE_PERSON = new Person(
            1L, null,
            DocumentType.DNI, "12345678",
            "Carlos", "Ramirez", "Torres",
            LocalDate.of(1990, 5, 15), Gender.MALE, "987654321",
            "PE", null,
            OffsetDateTime.now());

    @Test
    void create_withValidPayload_returns201WithBody() throws Exception {
        when(personUseCase.create(any())).thenReturn(SAMPLE_PERSON);

        mockMvc.perform(post("/api/v1/persons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreatePersonRequest(DocumentType.DNI, "12345678",
                                "Carlos", "Ramirez", "Torres",
                                LocalDate.of(1990, 5, 15), Gender.MALE, "987654321", "PE", "150101"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentNumber").value("12345678"))
                .andExpect(jsonPath("$.fullName").value("Ramirez Torres, Carlos"));
    }

    @Test
    void create_withMissingFirstName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/persons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"documentType\":\"DNI\",\"documentNumber\":\"12345678\"," +
                         "\"paternalSurname\":\"Ramirez\",\"maternalSurname\":\"Torres\"," +
                         "\"dateOfBirth\":\"1990-05-15\",\"gender\":\"MALE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_withExistingId_returns200() throws Exception {
        when(personUseCase.getById(1L)).thenReturn(SAMPLE_PERSON);

        mockMvc.perform(get("/api/v1/persons/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.documentType").value("DNI"));
    }

    @Test
    void getByDocument_withValidParams_returns200() throws Exception {
        when(personUseCase.getByDocument(DocumentType.DNI, "12345678")).thenReturn(SAMPLE_PERSON);

        mockMvc.perform(get("/api/v1/persons/by-document")
                .param("type", "DNI")
                .param("number", "12345678"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentNumber").value("12345678"));
    }

    @Test
    void update_withValidPayload_returns200() throws Exception {
        when(personUseCase.update(eq(1L), any())).thenReturn(SAMPLE_PERSON);

        mockMvc.perform(patch("/api/v1/persons/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new UpdatePersonRequest("Carlos", "Ramirez", "Torres",
                                LocalDate.of(1990, 5, 15), Gender.MALE, "987654321", "PE", "150101"))))
                .andExpect(status().isOk());
    }

    @Test
    void linkUser_returns200WithUpdatedUserId() throws Exception {
        Person linked = SAMPLE_PERSON.withUserId(42L);
        when(personUseCase.linkUser(1L, 42L)).thenReturn(linked);

        mockMvc.perform(put("/api/v1/persons/1/user/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(42));
    }
}
