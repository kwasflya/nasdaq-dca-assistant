package com.nasdaq.dca.job;

import com.nasdaq.dca.service.AlertService;
import com.nasdaq.dca.service.FuturesQuoteService;
import com.nasdaq.dca.service.MarketSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DailyMarketJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(DailyMarketJob.class);

    private final AlertService alertService;
    private final MarketSyncService marketSyncService;
    private final FuturesQuoteService futuresQuoteService;

    public DailyMarketJob(AlertService alertService, MarketSyncService marketSyncService,
                          FuturesQuoteService futuresQuoteService) {
        this.alertService = alertService;
        this.marketSyncService = marketSyncService;
        this.futuresQuoteService = futuresQuoteService;
    }

    @Scheduled(cron = "${app.scheduler.daily-cron}", zone = "${app.scheduler.zone}")
    public void runDailyAlert() {
        int priceCount = marketSyncService.syncDailyPrices("QQQ");
        int count = alertService.evaluateAndSendAll();
        LOGGER.info("daily nasdaq drawdown alert finished, syncedPriceCount={}, affectedCount={}", priceCount, count);
    }

    @Scheduled(cron = "${app.scheduler.futures-cron}", zone = "${app.scheduler.zone}")
    public void runFuturesQuoteSync() {
        futuresQuoteService.syncNow();
    }
}
