package com.anemiaguard.person.infrastructure.outbound.persistence.entity;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.BaseEntity;
import com.anemiaguard.person.domain.model.DocumentType;
import com.anemiaguard.person.domain.model.Gender;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "persons", schema = "auth_schema")
@Getter @Setter @NoArgsConstructor
public class PersonJpaEntity extends BaseEntity {

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", length = 20)
    private DocumentType documentType;

    @Column(name = "document_number", length = 20)
    private String documentNumber;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "paternal_surname", length = 100)
    private String paternalSurname;

    @Column(name = "maternal_surname", length = 100)
    private String maternalSurname;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10)
    private Gender gender;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "country_code", length = 2)
    private String countryCode;

    @Column(name = "ubigeo", length = 6)
    private String ubigeo;
}
