package com.nasdaq.dca.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class FundWatchRequest {

    @NotNull
    private Long userId;
    @NotBlank
    private String fundCode;
    @NotBlank
    private String fundName;
    @DecimalMin("1")
    private BigDecimal dailyAmount;
    @NotNull
    private BigDecimal feeRate;
    @NotNull
    private Integer confirmDays;
    @NotNull
    private Boolean alertEnabled;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFundCode() {
        return fundCode;
    }

    public void setFundCode(String fundCode) {
        this.fundCode = fundCode;
    }

    public String getFundName() {
        return fundName;
    }

    public void setFundName(String fundName) {
        this.fundName = fundName;
    }

    public BigDecimal getDailyAmount() {
        return dailyAmount;
    }

    public void setDailyAmount(BigDecimal dailyAmount) {
        this.dailyAmount = dailyAmount;
    }

    public BigDecimal getFeeRate() {
        return feeRate;
    }

    public void setFeeRate(BigDecimal feeRate) {
        this.feeRate = feeRate;
    }

    public Integer getConfirmDays() {
        return confirmDays;
    }

    public void setConfirmDays(Integer confirmDays) {
        this.confirmDays = confirmDays;
    }

    public Boolean getAlertEnabled() {
        return alertEnabled;
    }

    public void setAlertEnabled(Boolean alertEnabled) {
        this.alertEnabled = alertEnabled;
    }
}
