package com.nasdaq.dca.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    @Test
    void shouldCreateAndParseToken() {
        JwtService jwtService = new JwtService(new ObjectMapper(), "test-secret", 2);

        String token = jwtService.createToken(1L, "admin", true);
        CurrentUser currentUser = jwtService.parse(token);

        assertThat(currentUser.userId()).isEqualTo(1L);
        assertThat(currentUser.username()).isEqualTo("admin");
        assertThat(currentUser.adminFlag()).isTrue();
    }

    @Test
    void shouldRejectTamperedToken() {
        JwtService jwtService = new JwtService(new ObjectMapper(), "test-secret", 2);
        String token = jwtService.createToken(1L, "admin", true);

        assertThatThrownBy(() -> jwtService.parse(token + "x"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
