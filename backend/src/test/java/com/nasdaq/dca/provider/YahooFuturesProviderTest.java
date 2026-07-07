package com.nasdaq.dca.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.FuturesQuoteSnapshot;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class YahooFuturesProviderTest {

    @Test
    void shouldParseNasdaqFutureQuote() {
        String json = """
                {
                  "chart": {
                    "result": [
                      {
                        "meta": {
                          "symbol": "NQ=F",
                          "exchangeName": "CME",
                          "exchangeTimezoneName": "America/New_York",
                          "regularMarketTime": 1783411573,
                          "regularMarketPrice": 29656.75,
                          "fiftyTwoWeekHigh": 30968.0,
                          "fiftyTwoWeekLow": 22775.0,
                          "regularMarketDayHigh": 29973.75,
                          "regularMarketDayLow": 29558.5,
                          "regularMarketVolume": 79458,
                          "shortName": "Nasdaq 100 Sep 26",
                          "chartPreviousClose": 29941.0
                        },
                        "timestamp": [1783411573],
                        "indicators": {
                          "quote": [
                            {
                              "open": [29960.0],
                              "close": [29656.75],
                              "volume": [79458],
                              "low": [29558.5],
                              "high": [29973.75]
                            }
                          ]
                        }
                      }
                    ],
                    "error": null
                  }
                }
                """;
        YahooFuturesProvider provider = new YahooFuturesProvider(new ObjectMapper(),
                "https://query1.finance.yahoo.com/v8/finance/chart/NQ=F?interval=1d&range=1d");

        FuturesQuoteSnapshot snapshot = provider.parse(json);

        assertThat(snapshot.getSymbol()).isEqualTo("NQ=F");
        assertThat(snapshot.getRegularMarketPrice()).isEqualByComparingTo("29656.75");
        assertThat(snapshot.getDayChange()).isEqualByComparingTo("-284.25");
        assertThat(snapshot.getDayChangeRate()).isEqualByComparingTo("-0.009494");
        assertThat(snapshot.getDrawdownFromHigh()).isEqualByComparingTo("-0.042342");
        assertThat(snapshot.getFetchStatus()).isEqualTo("SUCCESS");
    }
}
