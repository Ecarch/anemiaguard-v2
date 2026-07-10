package com.anemiaguard.patient.domain.ubigeo;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ubigeos", schema = "clinical")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Ubigeo {

    @Id
    @Column(name = "codigo", length = 6, updatable = false, nullable = false)
    private String codigo;

    @Column(name = "departamento", nullable = false, length = 100)
    private String departamento;

    @Column(name = "provincia", nullable = false, length = 100)
    private String provincia;

    @Column(name = "distrito", nullable = false, length = 100)
    private String distrito;

    @Column(nullable = false)
    private boolean activo = true;
}
