package com.nasdaq.dca.dto;

import java.time.LocalDateTime;

public record UserAccountResponse(
        Long id,
        String username,
        String nickname,
        String email,
        Boolean adminFlag,
        Boolean enabled,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
