package com.nasdaq.dca.controller;

import com.nasdaq.dca.common.ApiResponse;
import com.nasdaq.dca.dto.FuturesQuoteDto;
import com.nasdaq.dca.service.FuturesQuoteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/futures/nasdaq")
public class FuturesController {

    private final FuturesQuoteService futuresQuoteService;

    public FuturesController(FuturesQuoteService futuresQuoteService) {
        this.futuresQuoteService = futuresQuoteService;
    }

    @GetMapping("/realtime")
    public ApiResponse<FuturesQuoteDto> realtime() {
        return ApiResponse.ok(futuresQuoteService.realtime());
    }

    @GetMapping("/history")
    public ApiResponse<List<FuturesQuoteDto>> history() {
        return ApiResponse.ok(futuresQuoteService.history());
    }

    @PostMapping("/sync-now")
    public ApiResponse<FuturesQuoteDto> syncNow() {
        return ApiResponse.ok(futuresQuoteService.syncNowDto());
    }
}
