package com.anemaguard.shared.mapper;

import com.anemaguard.shared.dto.UserResponse;
import com.anemaguard.domain.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", expression = "java(user.getRoles().stream().map(r -> r.getName()).toList())")
    UserResponse toResponse(User user);
}
