package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.dto.DashboardSummary;
import com.nasdaq.dca.entity.AlertEvent;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.mapper.AlertEventMapper;
import com.nasdaq.dca.mapper.AppUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class AlertService {

    private final AlertEventMapper alertEventMapper;
    private final AppUserMapper appUserMapper;
    private final DashboardService dashboardService;
    private final MailService mailService;

    public AlertService(AlertEventMapper alertEventMapper, AppUserMapper appUserMapper,
                        DashboardService dashboardService, MailService mailService) {
        this.alertEventMapper = alertEventMapper;
        this.appUserMapper = appUserMapper;
        this.dashboardService = dashboardService;
        this.mailService = mailService;
    }

    @Transactional(rollbackFor = Exception.class)
    public int evaluateAndSendAll() {
        List<AppUser> users = appUserMapper.selectList(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getEnabled, true));
        int sentOrRecorded = 0;
        for (AppUser user : users) {
            DashboardSummary summary = dashboardService.getSummary(user.getId(), "QQQ");
            if (summary.primaryDrawdown().triggerThreshold() == null) {
                continue;
            }
            recordAndSend(user, summary);
            sentOrRecorded++;
        }
        return sentOrRecorded;
    }

    public List<AlertEvent> history(Long userId) {
        return alertEventMapper.selectList(new LambdaQueryWrapper<AlertEvent>()
                .eq(userId != null, AlertEvent::getUserId, userId)
                .orderByDesc(AlertEvent::getCreatedAt)
                .last("LIMIT 100"));
    }

    private void recordAndSend(AppUser user, DashboardSummary summary) {
        BigDecimal threshold = summary.primaryDrawdown().triggerThreshold();
        LocalDate tradeDate = summary.primaryDrawdown().tradeDate();
        String idempotentKey = user.getId() + ":" + summary.fundCode() + ":" + summary.symbol() + ":" + tradeDate + ":" + threshold;
        Long count = alertEventMapper.selectCount(new LambdaQueryWrapper<AlertEvent>()
                .eq(AlertEvent::getIdempotentKey, idempotentKey));
        if (count != null && count > 0) {
            return;
        }
        AlertEvent event = new AlertEvent();
        event.setUserId(user.getId());
        event.setFundCode(summary.fundCode());
        event.setSymbol(summary.symbol());
        event.setTradeDate(tradeDate);
        event.setThresholdRate(threshold);
        event.setDrawdownRate(summary.primaryDrawdown().drawdownRate());
        event.setAddAmount(summary.projection().addAmount());
        event.setIdempotentKey(idempotentKey);
        try {
            mailService.sendAlert(user, buildSubject(summary), buildContent(summary));
            event.setMailStatus("SENT");
        } catch (Exception exception) {
            event.setMailStatus("FAILED");
            event.setErrorMessage(exception.getMessage());
        }
        alertEventMapper.insert(event);
    }

    private String buildSubject(DashboardSummary summary) {
        return "纳指定投提醒：已触发 " + thresholdText(summary) + "% 回撤阈值";
    }

    private String buildContent(DashboardSummary summary) {
        return """
                <!doctype html>
                <html>
                <body style="margin:0;background:#f5f5f5;font-family:Arial,'PingFang SC','Microsoft YaHei',sans-serif;color:#111;">
                  <div style="max-width:640px;margin:0 auto;padding:32px 20px;">
                    <div style="background:#fff;border-radius:24px;padding:32px;border:1px solid #eee;">
                      <p style="margin:0 0 8px;color:#999;font-size:12px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;">NASDAQ DCA ALERT</p>
                      <h1 style="margin:0 0 16px;font-size:28px;line-height:1.25;">纳指定投提醒</h1>
                      <p style="margin:0 0 24px;color:#666;font-size:15px;line-height:1.8;">纳指当前回撤已达到您设置的 <strong style="color:#111;">%s%%</strong> 阈值，请结合自身资金计划评估是否增加本次定投金额。</p>
                      <div style="border-top:1px solid #eee;border-bottom:1px solid #eee;margin:0 0 24px;padding:10px 0;">
                        %s
                        %s
                        %s
                        %s
                        %s
                        %s
                        %s
                      </div>
                      <a href="http://43.131.241.152/" style="display:inline-block;padding:14px 22px;border-radius:14px;background:#111;color:#fff;text-decoration:none;font-size:14px;font-weight:700;">进入系统查看</a>
                    </div>
                    <p style="margin:16px 0 0;color:#999;font-size:12px;line-height:1.6;">本提醒仅作为定投参考，不构成投资建议。</p>
                  </div>
                </body>
                </html>
                """.formatted(
                thresholdText(summary),
                row("标的", summary.symbol()),
                row("基金", summary.fundCode() + " " + summary.fundName()),
                row("交易日", summary.primaryDrawdown().tradeDate().toString()),
                row("最新收盘价", summary.primaryDrawdown().currentPrice().toPlainString()),
                row("当前回撤", summary.primaryDrawdown().drawdownRate().abs().movePointRight(2).stripTrailingZeros().toPlainString() + "%"),
                row("建议追加金额", summary.projection().addAmount().toPlainString() + " 元"),
                row("预计多买份额", summary.projection().extraShares().toPlainString())
        );
    }

    private String thresholdText(DashboardSummary summary) {
        return summary.primaryDrawdown().triggerThreshold()
                .movePointRight(2)
                .stripTrailingZeros()
                .toPlainString();
    }

    private String row(String label, String value) {
        return """
                <div style="display:flex;justify-content:space-between;gap:16px;padding:12px 0;border-bottom:1px solid #eee;">
                  <span style="color:#999;font-size:14px;">%s</span>
                  <strong style="color:#111;font-size:15px;text-align:right;">%s</strong>
                </div>
                """.formatted(HtmlUtils.htmlEscape(label), HtmlUtils.htmlEscape(value));
    }
}
