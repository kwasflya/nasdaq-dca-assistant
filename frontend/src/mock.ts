import type { DashboardSummary, AlertEvent } from './api'

export const mockSummary: DashboardSummary = {
  symbol: 'QQQ',
  fundCode: '161130',
  fundName: '易方达纳斯达克100ETF联接人民币A',
  latestPrice: {
    tradeDate: '2026-07-06',
    openPrice: 541.1,
    highPrice: 545,
    lowPrice: 529.8,
    closePrice: 532.4,
    volume: 70220000
  },
  latestNav: {
    navDate: '2026-07-06',
    unitNav: 2.982,
    accumulatedNav: 2.982,
    estimatedNav: 2.982
  },
  drawdowns: [
    { symbol: 'QQQ', tradeDate: '2026-07-06', windowType: 'ONE_YEAR', peakPrice: 562.9, currentPrice: 532.4, drawdownRate: -0.054184, triggerThreshold: 0.05 },
    { symbol: 'QQQ', tradeDate: '2026-07-06', windowType: 'THREE_YEAR', peakPrice: 562.9, currentPrice: 532.4, drawdownRate: -0.054184, triggerThreshold: 0.05 },
    { symbol: 'QQQ', tradeDate: '2026-07-06', windowType: 'ALL', peakPrice: 562.9, currentPrice: 532.4, drawdownRate: -0.054184, triggerThreshold: 0.05 }
  ],
  primaryDrawdown: { symbol: 'QQQ', tradeDate: '2026-07-06', windowType: 'ONE_YEAR', peakPrice: 562.9, currentPrice: 532.4, drawdownRate: -0.054184, triggerThreshold: 0.05 },
  projection: {
    dailyAmount: 50,
    addAmount: 50,
    estimatedNav: 2.982,
    baseShares: 16.744,
    addShares: 16.744,
    totalSharesWithAdd: 33.488,
    extraShares: 16.744,
    extraProfitToPeak: 2.86,
    profitAtPlus20: 10,
    annualizedProfit3y: 12.48,
    annualizedProfit5y: 23.37,
    annualizedProfit10y: 57.95
  },
  riskNotice: '本系统只做投资辅助分析，不构成买卖建议；基金实际确认净值以销售平台为准。'
}

export const mockAlerts: AlertEvent[] = [
  {
    id: 1,
    fundCode: '161130',
    symbol: 'QQQ',
    tradeDate: '2026-07-06',
    thresholdRate: 0.05,
    drawdownRate: -0.054184,
    addAmount: 50,
    mailStatus: 'FAILED',
    errorMessage: '未配置可用邮箱',
    createdAt: '2026-07-07T07:30:01'
  }
]
