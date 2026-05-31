package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.ChildDTO;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.spec.ChildSpecs;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.shared.mapper.ChildMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BuscarNinosUseCase {

    private final ChildRepository childRepo;
    private final ChildMapper mapper;

    public Page<ChildDTO> execute(String name, String zone, String district,
                                   Pageable pageable, Authentication auth) {
        UUID promotorId = isPromotor(auth) ? UUID.fromString(auth.getName()) : null;

        Specification<Child> spec = ChildSpecs.search(name, zone, promotorId);
        return childRepo.findAll(spec, pageable).map(mapper::toDTO);
    }

    private boolean isPromotor(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PROMOTOR"));
    }
}
