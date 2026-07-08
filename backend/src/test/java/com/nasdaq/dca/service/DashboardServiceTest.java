package com.nasdaq.dca.service;

import com.nasdaq.dca.mapper.AlertRuleMapper;
import com.nasdaq.dca.mapper.FundNavMapper;
import com.nasdaq.dca.mapper.FundWatchConfigMapper;
import com.nasdaq.dca.mapper.MarketDailyPriceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private MarketDailyPriceMapper marketDailyPriceMapper;

    @Mock
    private FundNavMapper fundNavMapper;

    @Mock
    private FundWatchConfigMapper fundWatchConfigMapper;

    @Mock
    private AlertRuleMapper alertRuleMapper;

    @Mock
    private DrawdownCalculator drawdownCalculator;

    @Mock
    private ProjectionCalculator projectionCalculator;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(marketDailyPriceMapper, fundNavMapper, fundWatchConfigMapper,
                alertRuleMapper, drawdownCalculator, projectionCalculator);
    }

    @Test
    void shouldAskUserToConfigureFundBeforeSummaryCalculation() {
        when(fundWatchConfigMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> dashboardService.getSummary(8L, "QQQ"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("请先配置基金");
        verifyNoInteractions(marketDailyPriceMapper, fundNavMapper, alertRuleMapper,
                drawdownCalculator, projectionCalculator);
    }
}
