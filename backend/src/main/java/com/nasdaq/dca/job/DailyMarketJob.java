package com.nasdaq.dca.job;

import com.nasdaq.dca.service.AlertService;
import com.nasdaq.dca.service.FundNavSyncService;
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
    private final FundNavSyncService fundNavSyncService;

    public DailyMarketJob(AlertService alertService, MarketSyncService marketSyncService,
                          FuturesQuoteService futuresQuoteService, FundNavSyncService fundNavSyncService) {
        this.alertService = alertService;
        this.marketSyncService = marketSyncService;
        this.futuresQuoteService = futuresQuoteService;
        this.fundNavSyncService = fundNavSyncService;
    }

    @Scheduled(cron = "${app.scheduler.daily-cron}", zone = "${app.scheduler.zone}")
    public void runDailyAlert() {
        int priceCount = marketSyncService.syncDailyPrices("QQQ");
        int count = alertService.evaluateAndSendAll();
        LOGGER.info("daily nasdaq drawdown alert finished, syncedPriceCount={}, affectedCount={}",
                priceCount, count);
    }

    @Scheduled(cron = "${app.scheduler.fund-cron}", zone = "${app.scheduler.zone}")
    public void runFundNavSync() {
        int fundCount = fundNavSyncService.syncConfiguredFunds();
        LOGGER.info("daily fund nav sync finished, syncedFundCount={}", fundCount);
    }

    @Scheduled(cron = "${app.scheduler.futures-cron}", zone = "${app.scheduler.zone}")
    public void runFuturesQuoteSync() {
        futuresQuoteService.syncNow();
    }
}
