package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nasdaq.dca.entity.FundNav;
import com.nasdaq.dca.entity.FundWatchConfig;
import com.nasdaq.dca.mapper.FundNavMapper;
import com.nasdaq.dca.mapper.FundWatchConfigMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class FundNavSyncService {

    private static final String DATA_SOURCE = "EASTMONEY";
    private static final String REFERER = "http://fundf10.eastmoney.com/";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;
    private final FundNavMapper fundNavMapper;
    private final FundWatchConfigMapper fundWatchConfigMapper;
    private final String historyUrl;
    private final int pageSize;

    public FundNavSyncService(ObjectMapper objectMapper, FundNavMapper fundNavMapper,
                              FundWatchConfigMapper fundWatchConfigMapper,
                              @Value("${app.fund.eastmoney.history-url}") String historyUrl,
                              @Value("${app.fund.eastmoney.page-size}") int pageSize) {
        this.objectMapper = objectMapper;
        this.fundNavMapper = fundNavMapper;
        this.fundWatchConfigMapper = fundWatchConfigMapper;
        this.historyUrl = historyUrl;
        this.pageSize = pageSize;
    }

    @Transactional(rollbackFor = Exception.class)
    public FundNav syncLatestFundNav(String fundCode) {
        List<FundNav> navs = fetchFundNavs(fundCode);
        if (navs.isEmpty()) {
            throw new IllegalStateException("Eastmoney fund nav response is empty: " + fundCode);
        }
        for (FundNav nav : navs) {
            upsert(nav);
        }
        return navs.stream()
                .max(Comparator.comparing(FundNav::getNavDate))
                .orElseThrow();
    }

    public int syncConfiguredFunds() {
        List<String> fundCodes = fundWatchConfigMapper.selectList(new LambdaQueryWrapper<FundWatchConfig>()
                        .select(FundWatchConfig::getFundCode)
                        .groupBy(FundWatchConfig::getFundCode))
                .stream()
                .map(FundWatchConfig::getFundCode)
                .toList();
        int syncedCount = 0;
        for (String fundCode : fundCodes) {
            syncedCount += syncLatestFundNav(fundCode) == null ? 0 : 1;
        }
        return syncedCount;
    }

    List<FundNav> fetchFundNavs(String fundCode) {
        String url = UriComponentsBuilder.fromHttpUrl(historyUrl)
                .queryParam("fundCode", fundCode)
                .queryParam("pageIndex", 1)
                .queryParam("pageSize", pageSize)
                .toUriString();
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.REFERER, REFERER);
        headers.set(HttpHeaders.USER_AGENT, USER_AGENT);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
        return parseFundNavs(fundCode, response.getBody());
    }

    List<FundNav> parseFundNavs(String fundCode, String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            if (root.path("ErrCode").asInt(-1) != 0) {
                throw new IllegalStateException("Eastmoney fund nav error: " + root.path("ErrMsg").asText());
            }
            JsonNode rows = root.path("Data").path("LSJZList");
            if (!rows.isArray()) {
                throw new IllegalStateException("Eastmoney fund nav response missing LSJZList");
            }
            List<FundNav> navs = new ArrayList<>();
            for (JsonNode row : rows) {
                navs.add(toFundNav(fundCode, row));
            }
            return navs;
        } catch (Exception exception) {
            throw new IllegalStateException("Eastmoney fund nav parse failed: " + fundCode, exception);
        }
    }

    private FundNav toFundNav(String fundCode, JsonNode row) {
        BigDecimal unitNav = decimal(row, "DWJZ");
        FundNav nav = new FundNav();
        nav.setFundCode(fundCode);
        nav.setNavDate(LocalDate.parse(text(row, "FSRQ")));
        nav.setUnitNav(unitNav);
        nav.setAccumulatedNav(decimalOrNull(row, "LJJZ"));
        nav.setEstimatedNav(unitNav);
        nav.setDataSource(DATA_SOURCE);
        return nav;
    }

    private void upsert(FundNav nav) {
        FundNav exists = fundNavMapper.selectOne(new LambdaQueryWrapper<FundNav>()
                .eq(FundNav::getFundCode, nav.getFundCode())
                .eq(FundNav::getNavDate, nav.getNavDate())
                .last("LIMIT 1"));
        if (exists == null) {
            fundNavMapper.insert(nav);
        } else {
            nav.setId(exists.getId());
            fundNavMapper.updateById(nav);
        }
    }

    private BigDecimal decimal(JsonNode node, String fieldName) {
        return new BigDecimal(text(node, fieldName));
    }

    private BigDecimal decimalOrNull(JsonNode node, String fieldName) {
        String value = node.path(fieldName).asText();
        return value == null || value.isBlank() ? null : new BigDecimal(value);
    }

    private String text(JsonNode node, String fieldName) {
        String value = node.path(fieldName).asText();
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Eastmoney fund nav missing field: " + fieldName);
        }
        return value;
    }
}
