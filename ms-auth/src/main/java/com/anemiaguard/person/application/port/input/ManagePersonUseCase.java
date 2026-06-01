package com.anemiaguard.person.application.port.input;

import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Person;

public interface ManagePersonUseCase {

    Person create(PersonCreateCommand command);

    Person getById(Long id);

    Person getByDocument(DocumentType documentType, String documentNumber);

    Person update(Long id, PersonUpdateCommand command);

    // Links a person record to an existing auth User
    Person linkUser(Long personId, Long userId);
}
