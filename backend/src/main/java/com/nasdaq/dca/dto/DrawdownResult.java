package com.nasdaq.dca.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DrawdownResult(
        String symbol,
        LocalDate tradeDate,
        String windowType,
        BigDecimal peakPrice,
        BigDecimal currentPrice,
        BigDecimal drawdownRate,
        BigDecimal triggerThreshold
) {
}
