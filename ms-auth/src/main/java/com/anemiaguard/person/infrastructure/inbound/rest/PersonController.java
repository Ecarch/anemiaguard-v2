package com.anemiaguard.person.infrastructure.inbound.rest;

import com.anemiaguard.person.application.port.input.ManagePersonUseCase;
import com.anemiaguard.person.application.port.input.PersonCreateCommand;
import com.anemiaguard.person.application.port.input.PersonUpdateCommand;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Person;
import com.anemiaguard.person.infrastructure.inbound.rest.dto.CreatePersonRequest;
import com.anemiaguard.person.infrastructure.inbound.rest.dto.PersonResponse;
import com.anemiaguard.person.infrastructure.inbound.rest.dto.UpdatePersonRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/persons")
@RequiredArgsConstructor
public class PersonController {

    private final ManagePersonUseCase personUseCase;

    @PostMapping
    @PreAuthorize("hasAuthority('PERSON_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public PersonResponse create(@RequestBody @Valid CreatePersonRequest req) {
        PersonCreateCommand cmd = new PersonCreateCommand(
                req.documentType(), req.documentNumber(),
                req.firstName(), req.paternalSurname(), req.maternalSurname(),
                req.dateOfBirth(), req.gender(), req.phone(),
                req.countryCode(), req.ubigeo());
        return toResponse(personUseCase.create(cmd));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERSON_MANAGE')")
    public PersonResponse getById(@PathVariable Long id) {
        return toResponse(personUseCase.getById(id));
    }

    @GetMapping("/by-document")
    @PreAuthorize("hasAuthority('PERSON_MANAGE')")
    public PersonResponse getByDocument(@RequestParam DocumentType type,
                                        @RequestParam String number) {
        return toResponse(personUseCase.getByDocument(type, number));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('PERSON_MANAGE')")
    public PersonResponse update(@PathVariable Long id,
                                 @RequestBody @Valid UpdatePersonRequest req) {
        PersonUpdateCommand cmd = new PersonUpdateCommand(
                req.firstName(), req.paternalSurname(), req.maternalSurname(),
                req.dateOfBirth(), req.gender(), req.phone(),
                req.countryCode(), req.ubigeo());
        return toResponse(personUseCase.update(id, cmd));
    }

    @PutMapping("/{personId}/user/{userId}")
    @PreAuthorize("hasAuthority('PERSON_MANAGE')")
    public PersonResponse linkUser(@PathVariable Long personId,
                                   @PathVariable Long userId) {
        return toResponse(personUseCase.linkUser(personId, userId));
    }

    private PersonResponse toResponse(Person p) {
        return new PersonResponse(p.id(), p.userId(),
                p.documentType() != null ? p.documentType().name() : null, p.documentNumber(),
                p.firstName(), p.paternalSurname(), p.maternalSurname(),
                p.fullName(), p.dateOfBirth(),
                p.gender() != null ? p.gender().name() : null,
                p.phone(), p.countryCode(), p.ubigeo());
    }
}
