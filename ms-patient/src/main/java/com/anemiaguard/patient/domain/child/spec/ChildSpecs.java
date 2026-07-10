package com.anemiaguard.patient.domain.child.spec;

import com.anemiaguard.patient.domain.child.Child;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ChildSpecs {

    private ChildSpecs() {}

    public static Specification<Child> search(String query, String comunidad, UUID promotorId) {
        return (root, q, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(root.get("lastName")), pattern),
                        cb.like(cb.lower(root.get("codigoNino")), pattern),
                        cb.like(cb.lower(root.get("dniNino")), pattern)
                ));
            }

            if (comunidad != null && !comunidad.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("comunidad")),
                        "%" + comunidad.toLowerCase() + "%"
                ));
            }

            // Row-level RBAC: PROMOTOR only sees their own children
            if (promotorId != null) {
                predicates.add(cb.equal(root.get("promotorId"), promotorId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
