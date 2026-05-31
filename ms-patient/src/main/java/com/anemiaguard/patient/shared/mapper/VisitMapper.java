package com.anemiaguard.patient.shared.mapper;

import com.anemiaguard.patient.api.visit.dto.VisitResponse;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface VisitMapper {

    VisitResponse toResponse(Visit visit);

    @Named("statusToString")
    default String statusToString(VisitStatus status) {
        return status == null ? null : status.name();
    }
}
