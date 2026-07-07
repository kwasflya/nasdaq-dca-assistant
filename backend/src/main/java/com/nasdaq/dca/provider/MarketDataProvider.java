package com.nasdaq.dca.provider;

import com.nasdaq.dca.entity.FundNav;
import com.nasdaq.dca.entity.MarketDailyPrice;

import java.util.List;
import java.util.Optional;

public interface MarketDataProvider {

    List<MarketDailyPrice> fetchDailyPrices(String symbol);

    Optional<FundNav> fetchLatestFundNav(String fundCode);
}
