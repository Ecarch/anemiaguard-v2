package com.anemaguard.patient.shared.mapper;

import com.anemaguard.patient.api.visit.dto.VisitResponse;
import com.anemaguard.patient.domain.visit.Visit;
import com.anemaguard.patient.domain.visit.VisitStatus;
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
