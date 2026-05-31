package com.anemiaguard.patient.api.child;

import com.anemiaguard.patient.api.child.dto.ChildDTO;
import com.anemiaguard.patient.api.child.dto.EmpadronamientoRequest;
import com.anemiaguard.patient.api.visit.dto.VisitResponse;
import com.anemiaguard.patient.application.child.BuscarNinosUseCase;
import com.anemiaguard.patient.application.child.ConsultarHistorialUseCase;
import com.anemiaguard.patient.application.child.EmpadronarNinoUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ninos")
@RequiredArgsConstructor
public class ChildController {

    private final EmpadronarNinoUseCase empadronar;
    private final BuscarNinosUseCase buscar;
    private final ConsultarHistorialUseCase historial;

    @PostMapping
    @PreAuthorize("hasRole('PROMOTOR') or hasRole('ADMIN')")
    public ResponseEntity<ChildDTO> empadronar(
            @Valid @RequestBody EmpadronamientoRequest request,
            Authentication auth) {
        UUID promotorId = UUID.fromString(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(empadronar.execute(request, promotorId));
    }

    @GetMapping
    @PreAuthorize("hasRole('PROMOTOR') or hasRole('SUPERVISOR') or hasRole('ADMIN') or hasRole('MEDICO') or hasRole('READONLY')")
    public Page<ChildDTO> buscar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String zona,
            @RequestParam(required = false) String district,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication auth) {
        return buscar.execute(search, zona, district, pageable, auth);
    }

    @GetMapping("/{id}/historial")
    @PreAuthorize("hasRole('PROMOTOR') or hasRole('SUPERVISOR') or hasRole('MEDICO') or hasRole('ADMIN')")
    public List<VisitResponse> historial(@PathVariable UUID id) {
        return historial.execute(id);
    }
}
