package com.anemiaguard.auth.application.port.output;

import java.util.Set;

public record JwtPayload(Long userId, Set<String> roles, Set<String> permissions, String status) {}
