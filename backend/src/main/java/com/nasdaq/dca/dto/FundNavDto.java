package com.nasdaq.dca.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FundNavDto(
        LocalDate navDate,
        BigDecimal unitNav,
        BigDecimal accumulatedNav,
        BigDecimal estimatedNav
) {
}
