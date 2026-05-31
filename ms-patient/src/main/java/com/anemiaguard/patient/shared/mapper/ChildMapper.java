package com.anemiaguard.patient.shared.mapper;

import com.anemiaguard.patient.api.child.dto.ChildDTO;
import com.anemiaguard.patient.api.child.dto.ChildResponse;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Sex;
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
