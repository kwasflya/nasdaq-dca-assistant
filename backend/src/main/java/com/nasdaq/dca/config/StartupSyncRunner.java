package com.nasdaq.dca.config;

import com.nasdaq.dca.service.AuthService;
import com.nasdaq.dca.service.FuturesQuoteService;
import com.nasdaq.dca.service.MarketSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StartupSyncRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(StartupSyncRunner.class);

    private final AuthService authService;
    private final MarketSyncService marketSyncService;
    private final FuturesQuoteService futuresQuoteService;

    public StartupSyncRunner(AuthService authService, MarketSyncService marketSyncService,
                             FuturesQuoteService futuresQuoteService) {
        this.authService = authService;
        this.marketSyncService = marketSyncService;
        this.futuresQuoteService = futuresQuoteService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        authService.ensureDefaultAdminPassword();
        try {
            int count = marketSyncService.syncDailyPrices("QQQ");
            LOGGER.info("startup QQQ daily price sync finished, count={}", count);
        } catch (Exception exception) {
            LOGGER.warn("startup QQQ daily price sync failed: {}", exception.getMessage());
        }
        try {
            futuresQuoteService.syncNow();
        } catch (Exception exception) {
            LOGGER.warn("startup NQ=F futures sync failed: {}", exception.getMessage());
        }
    }
}
