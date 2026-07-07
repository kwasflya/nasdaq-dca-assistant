package com.nasdaq.dca.dto;

import java.util.List;

public record DashboardSummary(
        String symbol,
        String fundCode,
        String fundName,
        DailyPriceDto latestPrice,
        FundNavDto latestNav,
        List<DrawdownResult> drawdowns,
        DrawdownResult primaryDrawdown,
        ProjectionResult projection,
        String riskNotice
) {
}
