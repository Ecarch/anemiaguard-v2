package com.example.person.application.port.output;

import com.example.person.domain.model.DocumentType;
import com.example.person.domain.model.Person;

import java.util.Optional;

public interface PersonRepositoryPort {

    Person save(Person person);

    Optional<Person> findById(Long id);

    Optional<Person> findByDocument(DocumentType documentType, String documentNumber);

    boolean existsByDocument(DocumentType documentType, String documentNumber);

    Optional<Person> findByUserId(Long userId);
}
