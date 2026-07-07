package com.nasdaq.dca.dto;

import java.math.BigDecimal;

public record ProjectionResult(
        BigDecimal dailyAmount,
        BigDecimal addAmount,
        BigDecimal estimatedNav,
        BigDecimal baseShares,
        BigDecimal addShares,
        BigDecimal totalSharesWithAdd,
        BigDecimal extraShares,
        BigDecimal extraProfitToPeak,
        BigDecimal profitAtPlus20,
        BigDecimal annualizedProfit3y,
        BigDecimal annualizedProfit5y,
        BigDecimal annualizedProfit10y
) {
}
