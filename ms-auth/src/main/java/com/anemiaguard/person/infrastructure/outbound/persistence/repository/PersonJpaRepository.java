package com.anemiaguard.person.infrastructure.outbound.persistence.repository;

import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.infrastructure.outbound.persistence.entity.PersonJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonJpaRepository extends JpaRepository<PersonJpaEntity, Long> {

    Optional<PersonJpaEntity> findByIdAndDeletedAtIsNull(Long id);

    Optional<PersonJpaEntity> findByDocumentTypeAndDocumentNumberAndDeletedAtIsNull(
            DocumentType documentType, String documentNumber);

    boolean existsByDocumentTypeAndDocumentNumberAndDeletedAtIsNull(
            DocumentType documentType, String documentNumber);

    Optional<PersonJpaEntity> findByUserIdAndDeletedAtIsNull(Long userId);
}
