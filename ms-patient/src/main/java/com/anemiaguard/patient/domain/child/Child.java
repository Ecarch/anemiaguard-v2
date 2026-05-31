package com.anemiaguard.patient.domain.child;

import com.anemiaguard.patient.api.child.dto.EmpadronamientoRequest;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "children", schema = "clinical")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Child {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "codigo_nino", unique = true, updatable = false, length = 36)
    private String codigoNino;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    private Sex sex;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String zone;

    @Column(name = "promotor_id", columnDefinition = "uuid")
    private UUID promotorId;

    @Column(name = "consent_given", nullable = false)
    private boolean consentGiven = false;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
        if (codigoNino == null) {
            codigoNino = UUID.randomUUID().toString();
        }
    }

    public static Child empadronar(EmpadronamientoRequest req, UUID promotorId) {
        return Child.builder()
                .firstName(req.firstName())
                .lastName(req.lastName())
                .birthDate(req.birthDate())
                .sex(req.sex())
                .district(req.district())
                .zone(req.zone())
                .promotorId(promotorId)
                .consentGiven(req.consentGiven())
                .build();
    }
}
