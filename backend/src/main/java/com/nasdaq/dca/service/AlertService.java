package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.dto.DashboardSummary;
import com.nasdaq.dca.entity.AlertEvent;
import com.nasdaq.dca.entity.AppUser;
import com.nasdaq.dca.mapper.AlertEventMapper;
import com.nasdaq.dca.mapper.AppUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        return "纳指回撤提醒 " + summary.primaryDrawdown().triggerThreshold().movePointRight(2).stripTrailingZeros().toPlainString() + "%";
    }

    private String buildContent(DashboardSummary summary) {
        return """
                纳指定投增强提醒

                标的：%s
                基金：%s %s
                交易日：%s
                最新收盘价：%s
                当前回撤：%s%%
                建议追加金额：%s 元
                预计多买份额：%s
                回到前高预计多盈利：%s 元

                风险提示：%s
                """.formatted(
                summary.symbol(),
                summary.fundCode(),
                summary.fundName(),
                summary.primaryDrawdown().tradeDate(),
                summary.primaryDrawdown().currentPrice(),
                summary.primaryDrawdown().drawdownRate().movePointRight(2),
                summary.projection().addAmount(),
                summary.projection().extraShares(),
                summary.projection().extraProfitToPeak(),
                summary.riskNotice()
        );
    }
}
