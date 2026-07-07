package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.dto.AlertRuleRequest;
import com.nasdaq.dca.dto.EmailConfigRequest;
import com.nasdaq.dca.dto.FundWatchRequest;
import com.nasdaq.dca.entity.AlertRule;
import com.nasdaq.dca.entity.EmailConfig;
import com.nasdaq.dca.entity.FundWatchConfig;
import com.nasdaq.dca.mapper.AlertRuleMapper;
import com.nasdaq.dca.mapper.EmailConfigMapper;
import com.nasdaq.dca.mapper.FundWatchConfigMapper;
import org.springframework.stereotype.Service;

@Service
public class ConfigService {

    private final EmailConfigMapper emailConfigMapper;
    private final FundWatchConfigMapper fundWatchConfigMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final CryptoService cryptoService;

    public ConfigService(EmailConfigMapper emailConfigMapper, FundWatchConfigMapper fundWatchConfigMapper,
                         AlertRuleMapper alertRuleMapper, CryptoService cryptoService) {
        this.emailConfigMapper = emailConfigMapper;
        this.fundWatchConfigMapper = fundWatchConfigMapper;
        this.alertRuleMapper = alertRuleMapper;
        this.cryptoService = cryptoService;
    }

    public EmailConfig saveEmailConfig(EmailConfigRequest request) {
        EmailConfig config = emailConfigMapper.selectOne(new LambdaQueryWrapper<EmailConfig>()
                .eq(EmailConfig::getUserId, request.getUserId())
                .last("LIMIT 1"));
        if (config == null) {
            config = new EmailConfig();
            config.setUserId(request.getUserId());
        }
        config.setSmtpHost(request.getSmtpHost());
        config.setSmtpPort(request.getSmtpPort());
        config.setUsername(request.getUsername());
        config.setPasswordCipher(cryptoService.encrypt(request.getPassword()));
        config.setTlsEnabled(request.getTlsEnabled());
        config.setSender(request.getSender());
        config.setEnabled(true);
        if (config.getId() == null) {
            emailConfigMapper.insert(config);
        } else {
            emailConfigMapper.updateById(config);
        }
        config.setPasswordCipher(null);
        return config;
    }

    public FundWatchConfig saveFund(FundWatchRequest request) {
        FundWatchConfig config = fundWatchConfigMapper.selectOne(new LambdaQueryWrapper<FundWatchConfig>()
                .eq(FundWatchConfig::getUserId, request.getUserId())
                .eq(FundWatchConfig::getFundCode, request.getFundCode())
                .last("LIMIT 1"));
        if (config == null) {
            config = new FundWatchConfig();
            config.setUserId(request.getUserId());
            config.setFundCode(request.getFundCode());
        }
        config.setFundName(request.getFundName());
        config.setDailyAmount(request.getDailyAmount());
        config.setFeeRate(request.getFeeRate());
        config.setConfirmDays(request.getConfirmDays());
        config.setAlertEnabled(request.getAlertEnabled());
        if (config.getId() == null) {
            fundWatchConfigMapper.insert(config);
        } else {
            fundWatchConfigMapper.updateById(config);
        }
        return config;
    }

    public AlertRule saveRule(AlertRuleRequest request) {
        AlertRule rule = alertRuleMapper.selectOne(new LambdaQueryWrapper<AlertRule>()
                .eq(AlertRule::getUserId, request.getUserId())
                .eq(AlertRule::getThresholdRate, request.getThresholdRate())
                .last("LIMIT 1"));
        if (rule == null) {
            rule = new AlertRule();
            rule.setUserId(request.getUserId());
            rule.setThresholdRate(request.getThresholdRate());
        }
        rule.setAddAmount(request.getAddAmount());
        rule.setCooldownDays(request.getCooldownDays());
        rule.setEnabled(request.getEnabled());
        if (rule.getId() == null) {
            alertRuleMapper.insert(rule);
        } else {
            alertRuleMapper.updateById(rule);
        }
        return rule;
    }
}
