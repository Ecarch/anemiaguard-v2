package com.anemiaguard.person.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.person.application.port.output.PersonRepositoryPort;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Person;
import com.anemiaguard.person.infrastructure.outbound.persistence.entity.PersonJpaEntity;
import com.anemiaguard.person.infrastructure.outbound.persistence.repository.PersonJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PersonRepositoryAdapter implements PersonRepositoryPort {

    private final PersonJpaRepository jpaRepository;

    @Override
    public Person save(Person person) {
        PersonJpaEntity entity;
        if (person.id() != null) {
            entity = jpaRepository.findByIdAndDeletedAtIsNull(person.id())
                    .orElseThrow(() -> new IllegalStateException("Person not found: " + person.id()));
            entity.setUpdatedAt(OffsetDateTime.now());
        } else {
            entity = new PersonJpaEntity();
            entity.setCreatedAt(OffsetDateTime.now());
            entity.setCreatedBy(0L);
        }
        entity.setUserId(person.userId());
        entity.setDocumentType(person.documentType());
        entity.setDocumentNumber(person.documentNumber());
        entity.setFirstName(person.firstName());
        entity.setPaternalSurname(person.paternalSurname());
        entity.setMaternalSurname(person.maternalSurname());
        entity.setDateOfBirth(person.dateOfBirth());
        entity.setGender(person.gender());
        entity.setPhone(person.phone());
        entity.setCountryCode(person.countryCode());
        entity.setUbigeo(person.ubigeo());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<Person> findById(Long id) {
        return jpaRepository.findByIdAndDeletedAtIsNull(id).map(this::toDomain);
    }

    @Override
    public Optional<Person> findByDocument(DocumentType documentType, String documentNumber) {
        return jpaRepository
                .findByDocumentTypeAndDocumentNumberAndDeletedAtIsNull(documentType, documentNumber)
                .map(this::toDomain);
    }

    @Override
    public boolean existsByDocument(DocumentType documentType, String documentNumber) {
        return jpaRepository
                .existsByDocumentTypeAndDocumentNumberAndDeletedAtIsNull(documentType, documentNumber);
    }

    @Override
    public Optional<Person> findByUserId(Long userId) {
        return jpaRepository.findByUserIdAndDeletedAtIsNull(userId).map(this::toDomain);
    }

    private Person toDomain(PersonJpaEntity e) {
        return new Person(e.getId(), e.getUserId(),
                e.getDocumentType(), e.getDocumentNumber(),
                e.getFirstName(), e.getPaternalSurname(), e.getMaternalSurname(),
                e.getDateOfBirth(), e.getGender(), e.getPhone(),
                e.getCountryCode(), e.getUbigeo(), e.getCreatedAt());
    }
}
