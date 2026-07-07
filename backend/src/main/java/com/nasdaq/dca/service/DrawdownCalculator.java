package com.nasdaq.dca.service;

import com.nasdaq.dca.dto.DrawdownResult;
import com.nasdaq.dca.entity.AlertRule;
import com.nasdaq.dca.entity.MarketDailyPrice;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class DrawdownCalculator {

    public DrawdownResult calculate(String symbol, String windowType, List<MarketDailyPrice> prices, List<AlertRule> rules) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("行情数据不能为空");
        }
        MarketDailyPrice latest = prices.stream()
                .max(Comparator.comparing(MarketDailyPrice::getTradeDate))
                .orElseThrow();
        BigDecimal peak = prices.stream()
                .map(MarketDailyPrice::getClosePrice)
                .max(Comparator.naturalOrder())
                .orElseThrow();
        BigDecimal drawdown = latest.getClosePrice()
                .subtract(peak)
                .divide(peak, 6, RoundingMode.HALF_UP);
        BigDecimal absDrawdown = drawdown.abs();
        BigDecimal threshold = findMatchedThreshold(absDrawdown, rules).orElse(null);
        return new DrawdownResult(symbol, latest.getTradeDate(), windowType, peak, latest.getClosePrice(), drawdown, threshold);
    }

    public Optional<BigDecimal> findMatchedThreshold(BigDecimal absDrawdown, List<AlertRule> rules) {
        return rules.stream()
                .filter(rule -> Boolean.TRUE.equals(rule.getEnabled()))
                .map(AlertRule::getThresholdRate)
                .filter(threshold -> absDrawdown.compareTo(threshold) >= 0)
                .max(Comparator.naturalOrder());
    }

    public List<MarketDailyPrice> filterByWindow(List<MarketDailyPrice> prices, LocalDate latestDate, String windowType) {
        LocalDate startDate = switch (windowType) {
            case "ONE_YEAR" -> latestDate.minusYears(1);
            case "THREE_YEAR" -> latestDate.minusYears(3);
            case "ALL" -> LocalDate.MIN;
            default -> throw new IllegalArgumentException("不支持的窗口类型: " + windowType);
        };
        return prices.stream()
                .filter(price -> !price.getTradeDate().isBefore(startDate))
                .toList();
    }
}
