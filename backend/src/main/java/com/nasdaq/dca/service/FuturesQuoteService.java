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
                        .eq(FuturesQuoteSnapshot::getSymbol, "NQ=F")
                        .orderByDesc(FuturesQuoteSnapshot::getCreatedAt)
                        .last("LIMIT 100"))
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
        return snapshot;
    }

    private FuturesQuoteSnapshot latestSnapshot() {
        return futuresQuoteSnapshotMapper.selectOne(new LambdaQueryWrapper<FuturesQuoteSnapshot>()
                .eq(FuturesQuoteSnapshot::getSymbol, "NQ=F")
                .orderByDesc(FuturesQuoteSnapshot::getCreatedAt)
                .last("LIMIT 1"));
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
