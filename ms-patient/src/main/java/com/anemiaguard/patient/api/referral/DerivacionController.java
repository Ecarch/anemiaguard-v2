package com.anemiaguard.patient.api.referral;

import com.anemiaguard.patient.api.referral.dto.AtenderDerivacionRequest;
import com.anemiaguard.patient.api.referral.dto.ReferralDTO;
import com.anemiaguard.patient.application.referral.AtenderDerivacionUseCase;
import com.anemiaguard.patient.application.referral.ConsultarDerivacionesUseCase;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/derivaciones")
@RequiredArgsConstructor
public class DerivacionController {

    private final ConsultarDerivacionesUseCase consultar;
    private final AtenderDerivacionUseCase atender;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPERVISOR') or hasRole('MEDICO')")
    public Page<ReferralDTO> listar(
            @RequestParam(required = false) ReferralStatus status,
            @PageableDefault(size = 20, sort = "referredAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return consultar.listar(status, pageable);
    }

    @GetMapping("/nino/{childId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPERVISOR') or hasRole('MEDICO') or hasRole('PROMOTOR')")
    public List<ReferralDTO> porNino(@PathVariable UUID childId) {
        return consultar.porNino(childId);
    }

    @PutMapping("/{id}/atender")
    @PreAuthorize("hasRole('ADMIN') or hasRole('MEDICO')")
    public ReferralDTO atender(
            @PathVariable UUID id,
            @Valid @RequestBody AtenderDerivacionRequest request) {
        return atender.atender(id, request);
    }
}
