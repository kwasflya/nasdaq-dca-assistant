package com.nasdaq.dca.controller;

import com.nasdaq.dca.common.ApiResponse;
import com.nasdaq.dca.dto.ChangePasswordRequest;
import com.nasdaq.dca.dto.CreateUserRequest;
import com.nasdaq.dca.dto.LoginRequest;
import com.nasdaq.dca.dto.LoginResponse;
import com.nasdaq.dca.dto.UpdateEmailRequest;
import com.nasdaq.dca.dto.UserAccountResponse;
import com.nasdaq.dca.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.ok(authService.login(request, servletRequest));
    }

    @GetMapping("/me")
    public ApiResponse<LoginResponse> me() {
        return ApiResponse.ok(authService.me());
    }

    @PostMapping("/change-password")
    public ApiResponse<String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ApiResponse.ok("密码已修改");
    }

    @PostMapping("/email")
    public ApiResponse<LoginResponse> updateEmail(@Valid @RequestBody UpdateEmailRequest request) {
        return ApiResponse.ok(authService.updateEmail(request));
    }

    @PostMapping("/users")
    public ApiResponse<LoginResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(authService.createUser(request));
    }

    @GetMapping("/users")
    public ApiResponse<List<UserAccountResponse>> users() {
        return ApiResponse.ok(authService.users());
    }

    @PostMapping("/logout")
    public ApiResponse<String> logout() {
        return ApiResponse.ok("已退出");
    }
}
