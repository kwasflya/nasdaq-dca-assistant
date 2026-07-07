package com.nasdaq.dca.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.FuturesQuoteSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class YahooFuturesProvider {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;
    private final String url;

    public YahooFuturesProvider(ObjectMapper objectMapper, @Value("${app.market.yahoo-futures.url}") String url) {
        this.objectMapper = objectMapper;
        this.url = url;
    }

    public FuturesQuoteSnapshot fetchNasdaqFuture() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT, "application/json");
        headers.set(HttpHeaders.USER_AGENT, "Mozilla/5.0");
        String response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class).getBody();
        return parse(response);
    }

    FuturesQuoteSnapshot parse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode error = root.path("chart").path("error");
            if (!error.isMissingNode() && !error.isNull()) {
                throw new IllegalStateException(error.toString());
            }
            JsonNode result = root.path("chart").path("result").get(0);
            if (result == null || result.isMissingNode()) {
                throw new IllegalStateException("Yahoo futures response missing result");
            }
            JsonNode meta = result.path("meta");
            JsonNode quote = result.path("indicators").path("quote").get(0);
            FuturesQuoteSnapshot snapshot = new FuturesQuoteSnapshot();
            snapshot.setSymbol(meta.path("symbol").asText("NQ=F"));
            snapshot.setShortName(text(meta, "shortName"));
            snapshot.setExchangeName(text(meta, "exchangeName"));
            snapshot.setExchangeTimezoneName(text(meta, "exchangeTimezoneName"));
            snapshot.setRegularMarketTime(meta.path("regularMarketTime").asLong());
            snapshot.setRegularMarketPrice(decimal(meta, "regularMarketPrice"));
            snapshot.setPreviousClose(decimal(meta, "chartPreviousClose"));
            snapshot.setDayHigh(decimal(meta, "regularMarketDayHigh"));
            snapshot.setDayLow(decimal(meta, "regularMarketDayLow"));
            snapshot.setDayOpen(firstDecimal(quote, "open"));
            snapshot.setVolume(meta.path("regularMarketVolume").asLong());
            snapshot.setFiftyTwoWeekHigh(decimal(meta, "fiftyTwoWeekHigh"));
            snapshot.setFiftyTwoWeekLow(decimal(meta, "fiftyTwoWeekLow"));
            fillDerivedFields(snapshot);
            snapshot.setFetchStatus("SUCCESS");
            return snapshot;
        } catch (Exception exception) {
            throw new IllegalStateException("Yahoo futures parse failed", exception);
        }
    }

    public FuturesQuoteSnapshot failedSnapshot(String message) {
        FuturesQuoteSnapshot snapshot = new FuturesQuoteSnapshot();
        snapshot.setSymbol("NQ=F");
        snapshot.setRegularMarketPrice(BigDecimal.ZERO);
        snapshot.setPreviousClose(BigDecimal.ZERO);
        snapshot.setFetchStatus("FAILED");
        snapshot.setErrorMessage(message);
        return snapshot;
    }

    private void fillDerivedFields(FuturesQuoteSnapshot snapshot) {
        BigDecimal current = valueOrZero(snapshot.getRegularMarketPrice());
        BigDecimal previousClose = valueOrZero(snapshot.getPreviousClose());
        snapshot.setDayChange(current.subtract(previousClose));
        snapshot.setDayChangeRate(rate(snapshot.getDayChange(), previousClose));
        snapshot.setDrawdownFromHigh(rate(current.subtract(valueOrZero(snapshot.getFiftyTwoWeekHigh())),
                snapshot.getFiftyTwoWeekHigh()));
        snapshot.setReboundFromLow(rate(current.subtract(valueOrZero(snapshot.getFiftyTwoWeekLow())),
                snapshot.getFiftyTwoWeekLow()));
        if (snapshot.getDayHigh() != null && snapshot.getDayLow() != null && previousClose.compareTo(BigDecimal.ZERO) > 0) {
            snapshot.setDayAmplitude(snapshot.getDayHigh().subtract(snapshot.getDayLow())
                    .divide(previousClose, 6, RoundingMode.HALF_UP));
        }
    }

    private BigDecimal rate(BigDecimal value, BigDecimal base) {
        if (base == null || base.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return value.divide(base, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        return value == null || value.isNull() ? null : value.asText();
    }

    private BigDecimal decimal(JsonNode node, String fieldName) {
        JsonNode value = node.get(fieldName);
        if (value == null || value.isNull()) {
            return null;
        }
        return new BigDecimal(value.asText());
    }

    private BigDecimal firstDecimal(JsonNode node, String fieldName) {
        JsonNode value = node.path(fieldName).get(0);
        if (value == null || value.isNull()) {
            return null;
        }
        return new BigDecimal(value.asText());
    }
}
