package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.entity.MarketDailyPrice;
import com.nasdaq.dca.mapper.MarketDailyPriceMapper;
import com.nasdaq.dca.provider.MarketDataProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MarketSyncService {

    private final MarketDataProvider marketDataProvider;
    private final MarketDailyPriceMapper marketDailyPriceMapper;

    public MarketSyncService(MarketDataProvider marketDataProvider, MarketDailyPriceMapper marketDailyPriceMapper) {
        this.marketDataProvider = marketDataProvider;
        this.marketDailyPriceMapper = marketDailyPriceMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public int syncDailyPrices(String symbol) {
        List<MarketDailyPrice> prices = marketDataProvider.fetchDailyPrices(symbol);
        int changedCount = 0;
        for (MarketDailyPrice price : prices) {
            MarketDailyPrice exists = marketDailyPriceMapper.selectOne(new LambdaQueryWrapper<MarketDailyPrice>()
                    .eq(MarketDailyPrice::getSymbol, price.getSymbol())
                    .eq(MarketDailyPrice::getTradeDate, price.getTradeDate())
                    .last("LIMIT 1"));
            if (exists == null) {
                marketDailyPriceMapper.insert(price);
            } else {
                price.setId(exists.getId());
                marketDailyPriceMapper.updateById(price);
            }
            changedCount++;
        }
        return changedCount;
    }
}
