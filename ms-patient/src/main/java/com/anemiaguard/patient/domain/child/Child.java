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

    // V005: reemplaza district + zone
    @Column(name = "ubigeo_codigo", length = 6)
    private String ubigeoCodigo;

    @Column(name = "comunidad", length = 150)
    private String comunidad;

    @Column(name = "address", columnDefinition = "text")
    private String address;

    @Column(name = "dni_nino", length = 8)
    private String dniNino;

    @Column(name = "promotor_id", columnDefinition = "uuid")
    private UUID promotorId;

    @Column(name = "consent_given", nullable = false)
    private boolean consentGiven = false;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
        if (codigoNino == null) {
            codigoNino = UUID.randomUUID().toString();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public static Child empadronar(EmpadronamientoRequest req, UUID promotorId) {
        return Child.builder()
                .firstName(req.firstName())
                .lastName(req.lastName())
                .birthDate(req.birthDate())
                .sex(req.sex())
                .ubigeoCodigo(req.ubigeoCodigo())
                .comunidad(req.comunidad())
                .address(req.address())
                .dniNino(req.dniNino())
                .promotorId(promotorId)
                .consentGiven(req.consentGiven())
                .build();
    }
}
