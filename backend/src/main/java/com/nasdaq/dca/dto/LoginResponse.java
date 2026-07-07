package com.nasdaq.dca.dto;

import java.time.LocalDateTime;

public record LoginResponse(
        String token,
        Long userId,
        String username,
        String nickname,
        String email,
        Boolean adminFlag,
        LocalDateTime lastLoginAt
) {
}
