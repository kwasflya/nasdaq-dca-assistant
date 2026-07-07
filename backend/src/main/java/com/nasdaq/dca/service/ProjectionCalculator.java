package com.nasdaq.dca.service;

import com.nasdaq.dca.dto.ProjectionResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ProjectionCalculator {

    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal ANNUAL_RETURN = new BigDecimal("0.08");

    public ProjectionResult calculate(BigDecimal dailyAmount, BigDecimal addAmount, BigDecimal nav,
                                      BigDecimal feeRate, BigDecimal drawdownRate) {
        if (nav == null || nav.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("基金净值必须大于 0");
        }
        BigDecimal actualDailyAmount = deductFee(dailyAmount, feeRate);
        BigDecimal actualAddAmount = deductFee(addAmount, feeRate);
        BigDecimal baseShares = actualDailyAmount.divide(nav, 6, RoundingMode.HALF_UP);
        BigDecimal addShares = actualAddAmount.divide(nav, 6, RoundingMode.HALF_UP);
        BigDecimal totalShares = baseShares.add(addShares);
        BigDecimal priceToPeakRate = estimatePriceToPeakRate(drawdownRate);
        BigDecimal extraProfitToPeak = addShares.multiply(nav).multiply(priceToPeakRate).setScale(4, RoundingMode.HALF_UP);
        BigDecimal profitAtPlus20 = addShares.multiply(nav).multiply(new BigDecimal("0.20")).setScale(4, RoundingMode.HALF_UP);
        return new ProjectionResult(
                dailyAmount,
                addAmount,
                nav,
                baseShares,
                addShares,
                totalShares,
                addShares,
                extraProfitToPeak,
                profitAtPlus20,
                compoundProfit(actualAddAmount, 3),
                compoundProfit(actualAddAmount, 5),
                compoundProfit(actualAddAmount, 10)
        );
    }

    private BigDecimal deductFee(BigDecimal amount, BigDecimal feeRate) {
        BigDecimal rate = feeRate == null ? BigDecimal.ZERO : feeRate;
        return amount.multiply(ONE.subtract(rate)).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal estimatePriceToPeakRate(BigDecimal drawdownRate) {
        BigDecimal absRate = drawdownRate == null ? BigDecimal.ZERO : drawdownRate.abs();
        if (absRate.compareTo(BigDecimal.ZERO) == 0 || absRate.compareTo(ONE) >= 0) {
            return BigDecimal.ZERO;
        }
        return ONE.divide(ONE.subtract(absRate), 8, RoundingMode.HALF_UP).subtract(ONE);
    }

    private BigDecimal compoundProfit(BigDecimal principal, int years) {
        BigDecimal futureValue = principal.multiply(ONE.add(ANNUAL_RETURN).pow(years));
        return futureValue.subtract(principal).setScale(4, RoundingMode.HALF_UP);
    }
}
