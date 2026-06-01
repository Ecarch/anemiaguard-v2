package com.anemiaguard.person.application.service;

import com.anemiaguard.person.application.port.input.ManagePersonUseCase;
import com.anemiaguard.person.application.port.input.PersonCreateCommand;
import com.anemiaguard.person.application.port.input.PersonUpdateCommand;
import com.anemiaguard.person.application.port.output.PersonRepositoryPort;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Person;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonService implements ManagePersonUseCase {

    private static final String ERR_NOT_FOUND       = "error.person.not_found";
    private static final String ERR_DOCUMENT_EXISTS = "error.person.document_already_exists";

    private final PersonRepositoryPort personRepository;

    @Override
    @Transactional
    public Person create(PersonCreateCommand cmd) {
        if (cmd.documentType() != null && cmd.documentNumber() != null
                && personRepository.existsByDocument(cmd.documentType(), cmd.documentNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_DOCUMENT_EXISTS);
        }
        Person person = new Person(null, null,
                cmd.documentType(), cmd.documentNumber(),
                cmd.firstName(), cmd.paternalSurname(), cmd.maternalSurname(),
                cmd.dateOfBirth(), cmd.gender(), cmd.phone(),
                cmd.countryCode(), cmd.ubigeo(), null);
        return personRepository.save(person);
    }

    @Override
    public Person getById(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_NOT_FOUND));
    }

    @Override
    public Person getByDocument(DocumentType documentType, String documentNumber) {
        return personRepository.findByDocument(documentType, documentNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_NOT_FOUND));
    }

    @Override
    @Transactional
    public Person update(Long id, PersonUpdateCommand cmd) {
        Person existing = personRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_NOT_FOUND));
        Person updated = new Person(existing.id(), existing.userId(),
                existing.documentType(), existing.documentNumber(),
                cmd.firstName(), cmd.paternalSurname(), cmd.maternalSurname(),
                cmd.dateOfBirth(), cmd.gender(), cmd.phone(),
                cmd.countryCode(), cmd.ubigeo(), existing.createdAt());
        return personRepository.save(updated);
    }

    @Override
    @Transactional
    public Person linkUser(Long personId, Long userId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_NOT_FOUND));
        return personRepository.save(person.withUserId(userId));
    }
}
