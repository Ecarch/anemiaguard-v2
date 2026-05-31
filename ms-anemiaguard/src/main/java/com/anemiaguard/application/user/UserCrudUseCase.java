package com.anemiaguard.application.user;

import com.anemiaguard.api.admin.dto.CreateUserRequest;
import com.anemiaguard.api.admin.dto.UpdateUserRequest;
import com.anemiaguard.shared.dto.UserResponse;
import com.anemiaguard.domain.model.Role;
import com.anemiaguard.domain.model.User;
import com.anemiaguard.infrastructure.persistence.RoleRepository;
import com.anemiaguard.infrastructure.persistence.UserRepository;
import com.anemiaguard.shared.exception.ConflictException;
import com.anemiaguard.shared.exception.ResourceNotFoundException;
import com.anemiaguard.shared.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserCrudUseCase {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAllByIsActiveTrue(pageable).map(userMapper::toResponse);
    }

    public UserResponse findById(UUID id) {
        return userMapper.toResponse(getUser(id));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email already in use: " + request.email());
        }

        Set<Role> roles = new HashSet<>();
        for (String roleName : request.roles()) {
            roles.add(roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName)));
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .phone(request.phone())
                .roles(roles)
                .build();

        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = getUser(id);
        if (request.fullName() != null) user.setFullName(request.fullName());
        if (request.phone() != null) user.setPhone(request.phone());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public void delete(UUID id) {
        getUser(id);
        userRepository.softDelete(id);
    }

    @Transactional
    public UserResponse assignRoles(UUID id, List<String> roleNames) {
        User user = getUser(id);
        Set<Role> roles = new HashSet<>();
        for (String name : roleNames) {
            roles.add(roleRepository.findByName(name)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + name)));
        }
        user.setRoles(roles);
        return userMapper.toResponse(userRepository.save(user));
    }

    private User getUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
