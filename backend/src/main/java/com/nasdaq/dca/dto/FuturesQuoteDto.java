package com.nasdaq.dca.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FuturesQuoteDto(
        String symbol,
        String shortName,
        String exchangeName,
        String exchangeTimezoneName,
        Long regularMarketTime,
        BigDecimal regularMarketPrice,
        BigDecimal previousClose,
        BigDecimal dayHigh,
        BigDecimal dayLow,
        BigDecimal dayOpen,
        Long volume,
        BigDecimal fiftyTwoWeekHigh,
        BigDecimal fiftyTwoWeekLow,
        BigDecimal dayChange,
        BigDecimal dayChangeRate,
        BigDecimal drawdownFromHigh,
        BigDecimal reboundFromLow,
        BigDecimal dayAmplitude,
        String fetchStatus,
        String errorMessage,
        LocalDateTime createdAt
) {
}
