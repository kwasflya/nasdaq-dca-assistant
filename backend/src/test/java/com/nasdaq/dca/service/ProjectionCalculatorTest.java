package com.nasdaq.dca.service;

import com.nasdaq.dca.dto.ProjectionResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectionCalculatorTest {

    private final ProjectionCalculator calculator = new ProjectionCalculator();

    @Test
    void shouldCalculateSharesAndPeakProfit() {
        ProjectionResult result = calculator.calculate(
                new BigDecimal("50"),
                new BigDecimal("100"),
                new BigDecimal("2.5"),
                new BigDecimal("0.001"),
                new BigDecimal("-0.20")
        );

        assertThat(result.baseShares()).isEqualByComparingTo("19.980000");
        assertThat(result.addShares()).isEqualByComparingTo("39.960000");
        assertThat(result.extraProfitToPeak()).isEqualByComparingTo("24.9750");
        assertThat(result.annualizedProfit3y()).isGreaterThan(BigDecimal.ZERO);
    }
}
