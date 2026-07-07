package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.auth.JwtService;
import com.nasdaq.dca.dto.ChangePasswordRequest;
import com.nasdaq.dca.dto.LoginRequest;
import com.nasdaq.dca.dto.LoginResponse;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.mapper.AppUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AppUserMapper appUserMapper;
    private final JwtService jwtService;

    public AuthService(AppUserMapper appUserMapper, JwtService jwtService) {
        this.appUserMapper = appUserMapper;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request, HttpServletRequest servletRequest) {
        AppUser user = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, request.getUsername())
                .eq(AppUser::getEnabled, true)
                .last("LIMIT 1"));
        if (user == null || user.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("账号或密码错误");
        }
        user.setLastLoginAt(LocalDateTime.now());
        user.setLastLoginIp(clientIp(servletRequest));
        appUserMapper.updateById(user);
        String token = jwtService.createToken(user.getId(), user.getUsername(), Boolean.TRUE.equals(user.getAdminFlag()));
        return toResponse(user, token);
    }

    public LoginResponse me() {
        AppUser user = appUserMapper.selectById(CurrentUserContext.userId());
        return toResponse(user, null);
    }

    public void changePassword(ChangePasswordRequest request) {
        AppUser user = appUserMapper.selectById(CurrentUserContext.userId());
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("原密码错误");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        appUserMapper.updateById(user);
    }

    public void ensureDefaultAdminPassword() {
        AppUser admin = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, "admin")
                .last("LIMIT 1"));
        if (admin != null && (admin.getPasswordHash() == null || admin.getPasswordHash().isBlank())) {
            admin.setPasswordHash(passwordEncoder.encode("admin123456"));
            appUserMapper.updateById(admin);
        }
    }

    private LoginResponse toResponse(AppUser user, String token) {
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getAdminFlag(), user.getLastLoginAt());
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
