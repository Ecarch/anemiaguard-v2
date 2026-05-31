package com.anemiaguard.patient.domain.visit;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "nutritional_data", schema = "clinical")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class NutritionalData {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "visit_id", unique = true, nullable = false, columnDefinition = "uuid")
    private UUID visitId;

    @Column(name = "iron_supplementation")
    private Boolean ironSupplementation;

    @Column(name = "last_supplement_date")
    private LocalDate lastSupplementDate;

    @Column(name = "complementary_feeding")
    private Boolean complementaryFeeding;

    @Column(name = "diarrhea_last_2w")
    private Boolean diarrheaLast2w;

    @Column(name = "parasitosis")
    private Boolean parasitosis;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = OffsetDateTime.now(); }
}
