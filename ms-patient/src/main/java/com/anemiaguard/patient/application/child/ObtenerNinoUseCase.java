package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.NinoDetalleDTO;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Guardian;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.GuardianRepository;
import com.anemiaguard.patient.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ObtenerNinoUseCase {

    private final ChildRepository childRepo;
    private final GuardianRepository guardianRepo;

    public NinoDetalleDTO execute(UUID id, Authentication auth) {
        Child child = childRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Niño no encontrado: " + id));

        if (isPromotor(auth)) {
            UUID promotorId = UUID.fromString(auth.getName());
            if (!promotorId.equals(child.getPromotorId())) {
                // Return 404 to avoid leaking existence of the resource
                throw new ResourceNotFoundException("Niño no encontrado: " + id);
            }
        }

        List<Guardian> guardians = guardianRepo.findByChildId(id);
        return toDetalle(child, guardians);
    }

    private boolean isPromotor(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PROMOTOR"));
    }

    private NinoDetalleDTO toDetalle(Child child, List<Guardian> guardians) {
        List<NinoDetalleDTO.GuardianDetalleDTO> guardianDTOs = guardians.stream()
                .map(g -> new NinoDetalleDTO.GuardianDetalleDTO(
                        g.getId(), g.getFullName(), g.getRelationship(),
                        g.getPhone(), g.getDni(), g.getEmail(), g.isPrimary()))
                .toList();

        return new NinoDetalleDTO(
                child.getId(), child.getCodigoNino(),
                child.getFirstName(), child.getLastName(),
                child.getBirthDate(), child.getSex(),
                child.getUbigeoCodigo(), child.getComunidad(),
                child.getAddress(), child.getDniNino(),
                child.isConsentGiven(),
                child.getCreatedAt(), child.getUpdatedAt(),
                guardianDTOs
        );
    }
}
