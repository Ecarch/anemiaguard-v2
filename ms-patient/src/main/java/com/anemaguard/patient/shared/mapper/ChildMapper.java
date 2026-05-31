package com.anemaguard.patient.shared.mapper;

import com.anemaguard.patient.api.child.dto.ChildDTO;
import com.anemaguard.patient.api.child.dto.ChildResponse;
import com.anemaguard.patient.domain.child.Child;
import com.anemaguard.patient.domain.child.Sex;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ChildMapper {

    ChildResponse toResponse(Child child);

    ChildDTO toDTO(Child child);

    @Named("sexToString")
    default String sexToString(Sex sex) {
        return sex == null ? null : sex.name();
    }
}
