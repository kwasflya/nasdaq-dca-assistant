package com.nasdaq.dca.provider;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.entity.FundNav;
import com.nasdaq.dca.entity.MarketDailyPrice;
import com.nasdaq.dca.mapper.FundNavMapper;
import com.nasdaq.dca.mapper.MarketDailyPriceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class MockMarketDataProvider implements MarketDataProvider {

    private final MarketDailyPriceMapper marketDailyPriceMapper;
    private final FundNavMapper fundNavMapper;

    public MockMarketDataProvider(MarketDailyPriceMapper marketDailyPriceMapper, FundNavMapper fundNavMapper) {
        this.marketDailyPriceMapper = marketDailyPriceMapper;
        this.fundNavMapper = fundNavMapper;
    }

    @Override
    public List<MarketDailyPrice> fetchDailyPrices(String symbol) {
        return marketDailyPriceMapper.selectList(new LambdaQueryWrapper<MarketDailyPrice>()
                .eq(MarketDailyPrice::getSymbol, symbol)
                .orderByAsc(MarketDailyPrice::getTradeDate));
    }

    @Override
    public Optional<FundNav> fetchLatestFundNav(String fundCode) {
        return Optional.ofNullable(fundNavMapper.selectOne(new LambdaQueryWrapper<FundNav>()
                .eq(FundNav::getFundCode, fundCode)
                .orderByDesc(FundNav::getNavDate)
                .last("LIMIT 1")));
    }
}
