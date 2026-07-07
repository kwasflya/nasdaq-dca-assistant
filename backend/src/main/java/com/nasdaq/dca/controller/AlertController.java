package com.nasdaq.dca.controller;

import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.common.ApiResponse;
import com.nasdaq.dca.entity.AlertEvent;
import com.nasdaq.dca.service.AlertService;
import com.nasdaq.dca.service.MarketSyncService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AlertController {

    private final AlertService alertService;
    private final MarketSyncService marketSyncService;

    public AlertController(AlertService alertService, MarketSyncService marketSyncService) {
        this.alertService = alertService;
        this.marketSyncService = marketSyncService;
    }

    @GetMapping("/alerts/history")
    public ApiResponse<List<AlertEvent>> history() {
        return ApiResponse.ok(alertService.history(CurrentUserContext.userId()));
    }

    @PostMapping("/jobs/sync-now")
    public ApiResponse<Integer> syncNow() {
        marketSyncService.syncDailyPrices("QQQ");
        return ApiResponse.ok(alertService.evaluateAndSendAll());
    }
}
