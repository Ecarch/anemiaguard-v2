package com.anemiaguard.patient.api.visit;

import com.anemiaguard.patient.api.visit.dto.CompletarVisitaRequest;
import com.anemiaguard.patient.api.visit.dto.RegistrarVisitaRequest;
import com.anemiaguard.patient.api.visit.dto.ResultadoIaDTO;
import com.anemiaguard.patient.api.visit.dto.VisitResponse;
import com.anemiaguard.patient.application.child.ConsultarHistorialUseCase;
import com.anemiaguard.patient.application.visit.CompletarVisitaUseCase;
import com.anemiaguard.patient.application.visit.ConsultarResultadoIaUseCase;
import com.anemiaguard.patient.application.visit.RegistrarVisitaUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/visitas")
@RequiredArgsConstructor
public class VisitController {

    private final RegistrarVisitaUseCase registrar;
    private final CompletarVisitaUseCase completar;
    private final ConsultarHistorialUseCase consultarHistorial;
    private final ConsultarResultadoIaUseCase resultadoIa;

    @PostMapping
    @PreAuthorize("hasRole('PROMOTOR')")
    public ResponseEntity<VisitResponse> registrar(
            @Valid @RequestBody RegistrarVisitaRequest request,
            Authentication auth) {
        UUID promotorId = UUID.fromString(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrar.execute(request, promotorId));
    }

    @PutMapping("/{id}/completar")
    @PreAuthorize("hasRole('PROMOTOR')")
    public ResponseEntity<Void> completar(
            @PathVariable UUID id,
            @Valid @RequestBody CompletarVisitaRequest request) {
        completar.execute(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/nino/{childId}")
    @PreAuthorize("hasRole('PROMOTOR') or hasRole('MEDICO') or hasRole('SUPERVISOR') or hasRole('ADMIN')")
    public List<VisitResponse> findByChild(@PathVariable UUID childId) {
        return consultarHistorial.execute(childId);
    }

    @GetMapping("/{id}/resultado")
    @PreAuthorize("hasRole('PROMOTOR') or hasRole('MEDICO') or hasRole('SUPERVISOR') or hasRole('ADMIN')")
    public ResultadoIaDTO resultado(@PathVariable UUID id) {
        return resultadoIa.execute(id);
    }
}
