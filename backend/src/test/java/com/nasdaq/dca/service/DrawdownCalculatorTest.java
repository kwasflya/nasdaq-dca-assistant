package com.nasdaq.dca.service;

import com.nasdaq.dca.dto.DrawdownResult;
import com.nasdaq.dca.entity.AlertRule;
import com.nasdaq.dca.entity.MarketDailyPrice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DrawdownCalculatorTest {

    private final DrawdownCalculator calculator = new DrawdownCalculator();

    @Test
    void shouldCalculateDrawdownAndMatchHighestThreshold() {
        List<MarketDailyPrice> prices = List.of(
                price("2026-01-01", "100"),
                price("2026-01-02", "120"),
                price("2026-01-03", "102")
        );
        List<AlertRule> rules = List.of(rule("0.05"), rule("0.10"), rule("0.20"));

        DrawdownResult result = calculator.calculate("QQQ", "ONE_YEAR", prices, rules);

        assertThat(result.peakPrice()).isEqualByComparingTo("120");
        assertThat(result.currentPrice()).isEqualByComparingTo("102");
        assertThat(result.drawdownRate()).isEqualByComparingTo("-0.150000");
        assertThat(result.triggerThreshold()).isEqualByComparingTo("0.10");
    }

    @Test
    void shouldFilterPricesByWindow() {
        List<MarketDailyPrice> prices = List.of(
                price("2023-07-01", "100"),
                price("2025-07-01", "120"),
                price("2026-07-01", "110")
        );

        List<MarketDailyPrice> filtered = calculator.filterByWindow(prices, LocalDate.parse("2026-07-01"), "ONE_YEAR");

        assertThat(filtered).hasSize(2);
    }

    private MarketDailyPrice price(String date, String close) {
        MarketDailyPrice price = new MarketDailyPrice();
        price.setTradeDate(LocalDate.parse(date));
        price.setClosePrice(new BigDecimal(close));
        return price;
    }

    private AlertRule rule(String threshold) {
        AlertRule rule = new AlertRule();
        rule.setThresholdRate(new BigDecimal(threshold));
        rule.setEnabled(true);
        return rule;
    }
}
