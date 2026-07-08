package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.dto.*;
import com.nasdaq.dca.entity.AlertRule;
import com.nasdaq.dca.entity.FundNav;
import com.nasdaq.dca.entity.FundWatchConfig;
import com.nasdaq.dca.entity.MarketDailyPrice;
import com.nasdaq.dca.mapper.AlertRuleMapper;
import com.nasdaq.dca.mapper.FundNavMapper;
import com.nasdaq.dca.mapper.FundWatchConfigMapper;
import com.nasdaq.dca.mapper.MarketDailyPriceMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private static final String DEFAULT_SYMBOL = "QQQ";
    private static final String RISK_NOTICE = "本系统只做投资辅助分析，不构成买卖建议；基金实际确认净值以销售平台为准。";

    private final MarketDailyPriceMapper marketDailyPriceMapper;
    private final FundNavMapper fundNavMapper;
    private final FundWatchConfigMapper fundWatchConfigMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final DrawdownCalculator drawdownCalculator;
    private final ProjectionCalculator projectionCalculator;

    public DashboardService(MarketDailyPriceMapper marketDailyPriceMapper, FundNavMapper fundNavMapper,
                            FundWatchConfigMapper fundWatchConfigMapper, AlertRuleMapper alertRuleMapper,
                            DrawdownCalculator drawdownCalculator, ProjectionCalculator projectionCalculator) {
        this.marketDailyPriceMapper = marketDailyPriceMapper;
        this.fundNavMapper = fundNavMapper;
        this.fundWatchConfigMapper = fundWatchConfigMapper;
        this.alertRuleMapper = alertRuleMapper;
        this.drawdownCalculator = drawdownCalculator;
        this.projectionCalculator = projectionCalculator;
    }

    public DashboardSummary getSummary(Long userId, String symbol) {
        String actualSymbol = symbol == null || symbol.isBlank() ? DEFAULT_SYMBOL : symbol;
        FundWatchConfig fund = latestFundConfig(userId);
        if (fund == null) {
            throw new IllegalArgumentException("请先配置基金");
        }
        List<MarketDailyPrice> prices = prices(actualSymbol);
        List<AlertRule> rules = rules(userId);
        MarketDailyPrice latestPrice = prices.stream().max(Comparator.comparing(MarketDailyPrice::getTradeDate)).orElseThrow();
        FundNav nav = latestNav(fund.getFundCode());
        LocalDate latestDate = latestPrice.getTradeDate();
        List<DrawdownResult> drawdowns = List.of("ONE_YEAR", "THREE_YEAR", "ALL").stream()
                .map(window -> drawdownCalculator.calculate(actualSymbol, window,
                        drawdownCalculator.filterByWindow(prices, latestDate, window), rules))
                .toList();
        DrawdownResult primary = drawdowns.stream()
                .filter(item -> "ONE_YEAR".equals(item.windowType()))
                .findFirst()
                .orElse(drawdowns.get(0));
        BigDecimal addAmount = matchedAddAmount(primary.triggerThreshold(), rules);
        ProjectionResult projection = projectionCalculator.calculate(
                fund.getDailyAmount(),
                addAmount,
                nav.getEstimatedNav() == null ? nav.getUnitNav() : nav.getEstimatedNav(),
                fund.getFeeRate(),
                primary.drawdownRate()
        );
        return new DashboardSummary(
                actualSymbol,
                fund.getFundCode(),
                fund.getFundName(),
                toPriceDto(latestPrice),
                toNavDto(nav),
                drawdowns,
                primary,
                projection,
                RISK_NOTICE
        );
    }

    public List<DailyPriceDto> getPrices(String symbol) {
        return prices(symbol).stream().map(this::toPriceDto).toList();
    }

    public List<FundNavDto> getFundNav(String fundCode) {
        return fundNavMapper.selectList(new LambdaQueryWrapper<FundNav>()
                        .eq(FundNav::getFundCode, fundCode)
                        .orderByAsc(FundNav::getNavDate))
                .stream()
                .map(this::toNavDto)
                .toList();
    }

    public FundWatchConfig latestFundConfig(Long userId) {
        return fundWatchConfigMapper.selectOne(new LambdaQueryWrapper<FundWatchConfig>()
                .eq(FundWatchConfig::getUserId, userId)
                .orderByDesc(FundWatchConfig::getId)
                .last("LIMIT 1"));
    }

    public List<AlertRule> rules(Long userId) {
        return alertRuleMapper.selectList(new LambdaQueryWrapper<AlertRule>()
                .eq(AlertRule::getUserId, userId)
                .orderByAsc(AlertRule::getThresholdRate));
    }

    private List<MarketDailyPrice> prices(String symbol) {
        List<MarketDailyPrice> prices = marketDailyPriceMapper.selectList(new LambdaQueryWrapper<MarketDailyPrice>()
                .eq(MarketDailyPrice::getSymbol, symbol)
                .orderByAsc(MarketDailyPrice::getTradeDate));
        if (prices.isEmpty()) {
            throw new IllegalStateException("没有找到行情数据: " + symbol);
        }
        return prices;
    }

    private FundNav latestNav(String fundCode) {
        FundNav nav = fundNavMapper.selectOne(new LambdaQueryWrapper<FundNav>()
                .eq(FundNav::getFundCode, fundCode)
                .orderByDesc(FundNav::getNavDate)
                .last("LIMIT 1"));
        if (nav == null) {
            throw new IllegalStateException("没有找到基金净值: " + fundCode);
        }
        return nav;
    }

    private BigDecimal matchedAddAmount(BigDecimal threshold, List<AlertRule> rules) {
        if (threshold == null) {
            return BigDecimal.ZERO;
        }
        return rules.stream()
                .filter(rule -> threshold.compareTo(rule.getThresholdRate()) == 0)
                .findFirst()
                .map(AlertRule::getAddAmount)
                .orElse(BigDecimal.ZERO);
    }

    private DailyPriceDto toPriceDto(MarketDailyPrice price) {
        return new DailyPriceDto(price.getTradeDate(), price.getOpenPrice(), price.getHighPrice(),
                price.getLowPrice(), price.getClosePrice(), price.getVolume());
    }

    private FundNavDto toNavDto(FundNav nav) {
        return new FundNavDto(nav.getNavDate(), nav.getUnitNav(), nav.getAccumulatedNav(), nav.getEstimatedNav());
    }
}
