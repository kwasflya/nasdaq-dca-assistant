package com.nasdaq.dca.auth;

public record CurrentUser(Long userId, String username, boolean adminFlag) {
}
