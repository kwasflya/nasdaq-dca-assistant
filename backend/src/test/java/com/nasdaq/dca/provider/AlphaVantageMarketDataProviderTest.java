package com.nasdaq.dca.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.MarketDailyPrice;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AlphaVantageMarketDataProviderTest {

    @Test
    void shouldParseAlphaVantageDailyPrices() {
        String json = """
                {
                  "Meta Data": {
                    "2. Symbol": "QQQ",
                    "3. Last Refreshed": "2026-07-06"
                  },
                  "Time Series (Daily)": {
                    "2026-07-06": {
                      "1. open": "719.9300",
                      "2. high": "726.0800",
                      "3. low": "718.4500",
                      "4. close": "722.8200",
                      "5. volume": "30220428"
                    },
                    "2026-07-02": {
                      "1. open": "725.5800",
                      "2. high": "730.8300",
                      "3. low": "707.5600",
                      "4. close": "712.6000",
                      "5. volume": "51086080"
                    }
                  }
                }
                """;
        AlphaVantageMarketDataProvider provider = new AlphaVantageMarketDataProvider(
                new ObjectMapper(),
                "https://www.alphavantage.co/query",
                "test-key",
                "compact"
        );

        List<MarketDailyPrice> prices = provider.parseDailyPrices("QQQ", json);

        assertThat(prices).hasSize(2);
        assertThat(prices.get(0).getTradeDate()).hasToString("2026-07-02");
        assertThat(prices.get(1).getClosePrice()).isEqualByComparingTo("722.8200");
        assertThat(prices.get(1).getVolume()).isEqualTo(30220428L);
        assertThat(prices.get(1).getDataSource()).isEqualTo("ALPHA_VANTAGE");
    }
}
