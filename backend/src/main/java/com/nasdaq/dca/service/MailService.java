package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.entity.EmailConfig;
import com.nasdaq.dca.mapper.EmailConfigMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
public class MailService {

    private final EmailConfigMapper emailConfigMapper;
    private final CryptoService cryptoService;

    public MailService(EmailConfigMapper emailConfigMapper, CryptoService cryptoService) {
        this.emailConfigMapper = emailConfigMapper;
        this.cryptoService = cryptoService;
    }

    public void sendTest(Long userId, String targetEmail) {
        send(userId, targetEmail, "纳指定投提醒系统测试邮件", "邮箱配置已生效。");
    }

    public void sendAlert(AppUser user, String subject, String content) {
        send(user.getId(), user.getEmail(), subject, content);
    }

    private void send(Long userId, String targetEmail, String subject, String content) {
        EmailConfig config = emailConfigMapper.selectOne(new LambdaQueryWrapper<EmailConfig>()
                .eq(EmailConfig::getUserId, userId)
                .eq(EmailConfig::getEnabled, true)
                .last("LIMIT 1"));
        if (config == null) {
            throw new IllegalStateException("未配置可用邮箱");
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.getSmtpHost());
        sender.setPort(config.getSmtpPort());
        sender.setUsername(config.getUsername());
        sender.setPassword(cryptoService.decrypt(config.getPasswordCipher()));
        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", String.valueOf(Boolean.TRUE.equals(config.getTlsEnabled())));
        properties.put("mail.smtp.connectiontimeout", "8000");
        properties.put("mail.smtp.timeout", "8000");
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(config.getSender());
        message.setTo(targetEmail);
        message.setSubject(subject);
        message.setText(content);
        sender.send(message);
    }
}
