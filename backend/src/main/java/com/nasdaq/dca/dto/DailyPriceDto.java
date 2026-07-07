package com.nasdaq.dca.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyPriceDto(
        LocalDate tradeDate,
        BigDecimal openPrice,
        BigDecimal highPrice,
        BigDecimal lowPrice,
        BigDecimal closePrice,
        Long volume
) {
}
