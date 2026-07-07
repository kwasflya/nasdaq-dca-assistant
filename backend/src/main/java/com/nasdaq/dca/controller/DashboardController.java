package com.nasdaq.dca.controller;

import com.nasdaq.dca.auth.CurrentUserContext;
import com.nasdaq.dca.common.ApiResponse;
import com.nasdaq.dca.dto.DailyPriceDto;
import com.nasdaq.dca.dto.DashboardSummary;
import com.nasdaq.dca.dto.FundNavDto;
import com.nasdaq.dca.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard/summary")
    public ApiResponse<DashboardSummary> summary(@RequestParam(defaultValue = "QQQ") String symbol) {
        return ApiResponse.ok(dashboardService.getSummary(CurrentUserContext.userId(), symbol));
    }

    @GetMapping("/market/prices")
    public ApiResponse<List<DailyPriceDto>> prices(@RequestParam(defaultValue = "QQQ") String symbol) {
        return ApiResponse.ok(dashboardService.getPrices(symbol));
    }

    @GetMapping("/funds/{code}/nav")
    public ApiResponse<List<FundNavDto>> fundNav(@PathVariable String code) {
        return ApiResponse.ok(dashboardService.getFundNav(code));
    }
}
