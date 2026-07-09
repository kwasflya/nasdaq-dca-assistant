package com.nasdaq.dca.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nasdaq.dca.dto.FuturesQuoteDto;
import com.nasdaq.dca.entity.FuturesQuoteSnapshot;
import com.nasdaq.dca.mapper.FuturesQuoteSnapshotMapper;
import com.nasdaq.dca.provider.YahooFuturesProvider;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FuturesQuoteService {

    private static final String SYMBOL = "NQ=F";
    private static final int HISTORY_LIMIT = 100;

    private final YahooFuturesProvider yahooFuturesProvider;
    private final FuturesQuoteSnapshotMapper futuresQuoteSnapshotMapper;

    public FuturesQuoteService(YahooFuturesProvider yahooFuturesProvider,
                               FuturesQuoteSnapshotMapper futuresQuoteSnapshotMapper) {
        this.yahooFuturesProvider = yahooFuturesProvider;
        this.futuresQuoteSnapshotMapper = futuresQuoteSnapshotMapper;
    }

    public FuturesQuoteDto realtime() {
        FuturesQuoteSnapshot latest = latestSnapshot();
        if (latest == null) {
            return toDto(syncNow());
        }
        return toDto(latest);
    }

    public List<FuturesQuoteDto> history() {
        return futuresQuoteSnapshotMapper.selectList(new LambdaQueryWrapper<FuturesQuoteSnapshot>()
                        .eq(FuturesQuoteSnapshot::getSymbol, SYMBOL)
                        .orderByDesc(FuturesQuoteSnapshot::getCreatedAt)
                        .orderByDesc(FuturesQuoteSnapshot::getId)
                        .last("LIMIT " + HISTORY_LIMIT))
                .stream()
                .map(this::toDto)
                .toList();
    }

    public FuturesQuoteDto syncNowDto() {
        return toDto(syncNow());
    }

    public FuturesQuoteSnapshot syncNow() {
        FuturesQuoteSnapshot snapshot;
        try {
            snapshot = yahooFuturesProvider.fetchNasdaqFuture();
        } catch (Exception exception) {
            snapshot = yahooFuturesProvider.failedSnapshot(exception.getMessage());
        }
        futuresQuoteSnapshotMapper.insert(snapshot);
        trimHistory(snapshot.getSymbol());
        return snapshot;
    }

    private FuturesQuoteSnapshot latestSnapshot() {
        return futuresQuoteSnapshotMapper.selectOne(new LambdaQueryWrapper<FuturesQuoteSnapshot>()
                .eq(FuturesQuoteSnapshot::getSymbol, SYMBOL)
                .orderByDesc(FuturesQuoteSnapshot::getCreatedAt)
                .orderByDesc(FuturesQuoteSnapshot::getId)
                .last("LIMIT 1"));
    }

    private void trimHistory(String symbol) {
        String actualSymbol = symbol == null || symbol.isBlank() ? SYMBOL : symbol;
        List<FuturesQuoteSnapshot> expired = futuresQuoteSnapshotMapper.selectList(new LambdaQueryWrapper<FuturesQuoteSnapshot>()
                .eq(FuturesQuoteSnapshot::getSymbol, actualSymbol)
                .orderByDesc(FuturesQuoteSnapshot::getCreatedAt)
                .orderByDesc(FuturesQuoteSnapshot::getId)
                .last("LIMIT 18446744073709551615 OFFSET " + HISTORY_LIMIT));
        for (FuturesQuoteSnapshot item : expired) {
            futuresQuoteSnapshotMapper.deleteById(item.getId());
        }
    }

    private FuturesQuoteDto toDto(FuturesQuoteSnapshot snapshot) {
        return new FuturesQuoteDto(snapshot.getSymbol(), snapshot.getShortName(), snapshot.getExchangeName(),
                snapshot.getExchangeTimezoneName(), snapshot.getRegularMarketTime(), snapshot.getRegularMarketPrice(),
                snapshot.getPreviousClose(), snapshot.getDayHigh(), snapshot.getDayLow(), snapshot.getDayOpen(),
                snapshot.getVolume(), snapshot.getFiftyTwoWeekHigh(), snapshot.getFiftyTwoWeekLow(),
                snapshot.getDayChange(), snapshot.getDayChangeRate(), snapshot.getDrawdownFromHigh(),
                snapshot.getReboundFromLow(), snapshot.getDayAmplitude(), snapshot.getFetchStatus(),
                snapshot.getErrorMessage(), snapshot.getCreatedAt());
    }
}
