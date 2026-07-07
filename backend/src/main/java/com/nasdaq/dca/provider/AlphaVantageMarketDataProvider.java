package com.nasdaq.dca.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.FundNav;
import com.nasdaq.dca.entity.MarketDailyPrice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Primary
@Component
@ConditionalOnProperty(prefix = "app.market.alpha-vantage", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AlphaVantageMarketDataProvider implements MarketDataProvider {

    private static final String TIME_SERIES_DAILY = "TIME_SERIES_DAILY";
    private static final String TIME_SERIES_NODE = "Time Series (Daily)";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String apiKey;
    private final String outputSize;

    public AlphaVantageMarketDataProvider(ObjectMapper objectMapper,
                                          @Value("${app.market.alpha-vantage.base-url}") String baseUrl,
                                          @Value("${app.market.alpha-vantage.api-key}") String apiKey,
                                          @Value("${app.market.alpha-vantage.output-size}") String outputSize) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.outputSize = outputSize;
    }

    @Override
    public List<MarketDailyPrice> fetchDailyPrices(String symbol) {
        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .queryParam("function", TIME_SERIES_DAILY)
                .queryParam("symbol", symbol)
                .queryParam("outputsize", outputSize)
                .queryParam("apikey", apiKey)
                .toUriString();
        String response = restTemplate.getForObject(url, String.class);
        return parseDailyPrices(symbol, response);
    }

    @Override
    public Optional<FundNav> fetchLatestFundNav(String fundCode) {
        return Optional.empty();
    }

    List<MarketDailyPrice> parseDailyPrices(String symbol, String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            if (root.has("Error Message")) {
                throw new IllegalStateException("Alpha Vantage symbol error: " + root.get("Error Message").asText());
            }
            if (root.has("Note")) {
                throw new IllegalStateException("Alpha Vantage rate limit: " + root.get("Note").asText());
            }
            JsonNode series = root.get(TIME_SERIES_NODE);
            if (series == null || !series.isObject()) {
                throw new IllegalStateException("Alpha Vantage response missing daily series");
            }
            List<MarketDailyPrice> prices = new ArrayList<>();
            series.fields().forEachRemaining(entry -> prices.add(toPrice(symbol, entry.getKey(), entry.getValue())));
            prices.sort(Comparator.comparing(MarketDailyPrice::getTradeDate));
            return prices;
        } catch (Exception exception) {
            throw new IllegalStateException("Alpha Vantage daily price parse failed", exception);
        }
    }

    private MarketDailyPrice toPrice(String symbol, String tradeDate, JsonNode node) {
        MarketDailyPrice price = new MarketDailyPrice();
        price.setSymbol(symbol);
        price.setTradeDate(LocalDate.parse(tradeDate));
        price.setOpenPrice(decimal(node, "1. open"));
        price.setHighPrice(decimal(node, "2. high"));
        price.setLowPrice(decimal(node, "3. low"));
        price.setClosePrice(decimal(node, "4. close"));
        price.setVolume(node.get("5. volume").asLong());
        price.setDataSource("ALPHA_VANTAGE");
        return price;
    }

    private BigDecimal decimal(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null) {
            throw new IllegalStateException("Alpha Vantage response missing field: " + fieldName);
        }
        return new BigDecimal(value.asText());
    }
}
