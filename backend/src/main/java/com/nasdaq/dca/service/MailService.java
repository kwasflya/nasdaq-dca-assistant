package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.config.MailProperties;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.entity.MailSendLog;
import com.nasdaq.dca.mapper.MailSendLogMapper;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

@Service
public class MailService {

    private final MailProperties mailProperties;
    private final MailSendLogMapper mailSendLogMapper;

    public MailService(MailProperties mailProperties, MailSendLogMapper mailSendLogMapper) {
        this.mailProperties = mailProperties;
        this.mailSendLogMapper = mailSendLogMapper;
    }

    public void sendTest(Long userId, String targetEmail) {
        send(userId, "TEST", targetEmail, "纳指定投提醒系统测试邮件", buildTestContent(targetEmail));
    }

    public void sendAlert(AppUser user, String subject, String content) {
        send(user.getId(), "ALERT", user.getEmail(), subject, content);
    }

    public List<MailSendLog> logs(Long userId) {
        boolean admin = CurrentUserContext.get() != null && CurrentUserContext.get().adminFlag();
        return mailSendLogMapper.selectList(new LambdaQueryWrapper<MailSendLog>()
                .eq(!admin, MailSendLog::getUserId, userId)
                .orderByDesc(MailSendLog::getCreatedAt)
                .last("LIMIT 100"));
    }

    private void send(Long userId, String mailType, String targetEmail, String subject, String content) {
        if (mailProperties.getPassword() == null || mailProperties.getPassword().isBlank()) {
            record(userId, mailType, targetEmail, subject, content, "FAILED", "系统邮箱未配置");
            throw new IllegalStateException("系统邮箱未配置");
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(mailProperties.getHost());
        sender.setPort(mailProperties.getPort());
        sender.setUsername(mailProperties.getUsername());
        sender.setPassword(mailProperties.getPassword());
        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.ssl.enable", String.valueOf(Boolean.TRUE.equals(mailProperties.getSslEnabled())));
        properties.put("mail.smtp.ssl.trust", mailProperties.getSslTrust());
        properties.put("mail.smtp.ssl.protocols", mailProperties.getSslProtocols());
        properties.put("mail.smtp.starttls.enable", String.valueOf(Boolean.TRUE.equals(mailProperties.getStarttlsEnabled())));
        properties.put("mail.smtp.connectiontimeout", "8000");
        properties.put("mail.smtp.timeout", "8000");
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(mailProperties.getSender());
            helper.setTo(targetEmail);
            helper.setSubject(subject);
            helper.setText(content, true);
            sender.send(message);
            record(userId, mailType, targetEmail, subject, content, "SENT", null);
        } catch (Exception exception) {
            record(userId, mailType, targetEmail, subject, content, "FAILED", exception.getMessage());
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    private void record(Long userId, String mailType, String targetEmail, String subject, String content,
                        String status, String errorMessage) {
        MailSendLog log = new MailSendLog();
        log.setUserId(userId);
        log.setMailType(mailType);
        log.setFromEmail(mailProperties.getSender());
        log.setToEmail(targetEmail);
        log.setSubject(subject);
        log.setContent(content);
        log.setSendStatus(status);
        log.setErrorMessage(errorMessage);
        log.setSentAt(LocalDateTime.now());
        mailSendLogMapper.insert(log);
    }

    private String buildTestContent(String targetEmail) {
        return """
                <!doctype html>
                <html>
                <body style="margin:0;background:#f5f5f5;font-family:Arial,'PingFang SC','Microsoft YaHei',sans-serif;color:#111;">
                  <div style="max-width:560px;margin:0 auto;padding:32px 20px;">
                    <div style="background:#fff;border-radius:24px;padding:32px;border:1px solid #eee;">
                      <p style="margin:0 0 8px;color:#999;font-size:12px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;">NASDAQ DCA</p>
                      <h1 style="margin:0 0 16px;font-size:26px;line-height:1.25;">邮件提醒已启用</h1>
                      <p style="margin:0 0 20px;color:#666;font-size:15px;line-height:1.8;">这是一封测试邮件。系统后续会将纳指定投提醒发送到：</p>
                      <div style="margin:0 0 24px;padding:16px;border-radius:16px;background:#f7f7f7;font-size:18px;font-weight:700;">%s</div>
                      <a href="http://43.131.241.152/" style="display:inline-block;padding:14px 22px;border-radius:14px;background:#111;color:#fff;text-decoration:none;font-size:14px;font-weight:700;">进入系统查看</a>
                    </div>
                    <p style="margin:16px 0 0;color:#999;font-size:12px;line-height:1.6;">本邮件由纳指定投助手自动发送。</p>
                  </div>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(targetEmail));
    }
}
