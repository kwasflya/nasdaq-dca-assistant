package com.nasdaq.dca.controller;

import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.common.ApiResponse;
import com.nasdaq.dca.dto.AlertRuleRequest;
import com.nasdaq.dca.dto.EmailConfigRequest;
import com.nasdaq.dca.dto.FundWatchRequest;
import com.nasdaq.dca.entity.AlertRule;
import com.nasdaq.dca.entity.EmailConfig;
import com.nasdaq.dca.entity.FundWatchConfig;
import com.nasdaq.dca.mapper.AppUserMapper;
import com.nasdaq.dca.service.ConfigService;
import com.nasdaq.dca.service.MailService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final ConfigService configService;
    private final MailService mailService;
    private final AppUserMapper appUserMapper;

    public ConfigController(ConfigService configService, MailService mailService, AppUserMapper appUserMapper) {
        this.configService = configService;
        this.mailService = mailService;
        this.appUserMapper = appUserMapper;
    }

    @PostMapping("/email")
    public ApiResponse<EmailConfig> saveEmail(@Valid @RequestBody EmailConfigRequest request) {
        request.setUserId(CurrentUserContext.userId());
        return ApiResponse.ok(configService.saveEmailConfig(request));
    }

    @PostMapping("/email/test")
    public ApiResponse<String> testEmail() {
        Long userId = CurrentUserContext.userId();
        String email = appUserMapper.selectById(userId).getEmail();
        mailService.sendTest(userId, email);
        return ApiResponse.ok("测试邮件已发送");
    }

    @PostMapping("/funds")
    public ApiResponse<FundWatchConfig> saveFund(@Valid @RequestBody FundWatchRequest request) {
        request.setUserId(CurrentUserContext.userId());
        return ApiResponse.ok(configService.saveFund(request));
    }

    @PostMapping("/alert-rules")
    public ApiResponse<AlertRule> saveAlertRule(@Valid @RequestBody AlertRuleRequest request) {
        request.setUserId(CurrentUserContext.userId());
        return ApiResponse.ok(configService.saveRule(request));
    }
}
