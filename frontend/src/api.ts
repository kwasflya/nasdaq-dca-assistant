import axios from 'axios'

export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export interface LoginResponse {
  token: string | null
  userId: number
  username: string
  nickname: string
  email: string
  adminFlag: boolean
  lastLoginAt?: string
}

export interface UserAccount {
  id: number
  username: string
  nickname: string
  email: string
  adminFlag: boolean
  enabled: boolean
  lastLoginAt?: string
  createdAt?: string
}

export interface DailyPrice {
  tradeDate: string
  openPrice: number
  highPrice: number
  lowPrice: number
  closePrice: number
  volume: number
}

export interface FundNav {
  navDate: string
  unitNav: number
  accumulatedNav: number
  estimatedNav: number
}

export interface DrawdownResult {
  symbol: string
  tradeDate: string
  windowType: string
  peakPrice: number
  currentPrice: number
  drawdownRate: number
  triggerThreshold: number | null
}

export interface ProjectionResult {
  dailyAmount: number
  addAmount: number
  estimatedNav: number
  baseShares: number
  addShares: number
  totalSharesWithAdd: number
  extraShares: number
  extraProfitToPeak: number
  profitAtPlus20: number
  annualizedProfit3y: number
  annualizedProfit5y: number
  annualizedProfit10y: number
}

export interface DashboardSummary {
  symbol: string
  fundCode: string
  fundName: string
  latestPrice: DailyPrice
  latestNav: FundNav
  drawdowns: DrawdownResult[]
  primaryDrawdown: DrawdownResult
  projection: ProjectionResult
  riskNotice: string
}

export interface FuturesQuote {
  symbol: string
  shortName: string
  exchangeName: string
  exchangeTimezoneName: string
  regularMarketTime: number
  regularMarketPrice: number
  previousClose: number
  dayHigh: number
  dayLow: number
  dayOpen: number
  volume: number
  fiftyTwoWeekHigh: number
  fiftyTwoWeekLow: number
  dayChange: number
  dayChangeRate: number
  drawdownFromHigh: number
  reboundFromLow: number
  dayAmplitude: number
  fetchStatus: string
  errorMessage?: string
  createdAt: string
}

export interface AlertEvent {
  id: number
  fundCode: string
  symbol: string
  tradeDate: string
  thresholdRate: number
  drawdownRate: number
  addAmount: number
  mailStatus: string
  errorMessage?: string
  createdAt: string
}

export interface MailSendLog {
  id: number
  userId: number
  mailType: string
  fromEmail: string
  toEmail: string
  subject: string
  content: string
  sendStatus: string
  errorMessage?: string
  sentAt?: string
  createdAt: string
}

export interface AlertRule {
  id?: number
  userId: number
  thresholdRate: number
  addAmount: number
  cooldownDays: number
  enabled: boolean
}

export interface FundWatchConfig {
  id?: number
  userId: number
  fundCode: string
  fundName: string
  dailyAmount: number
  feeRate: number
  confirmDays: number
  alertEnabled: boolean
}

const http = axios.create({
  baseURL: '',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('nasdaq-dca-token')
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('nasdaq-dca-token')
    }
    return Promise.reject(error)
  }
)

export async function login(username: string, password: string) {
  const { data } = await http.post<ApiResponse<LoginResponse>>('/api/auth/login', { username, password })
  return data.data
}

export async function me() {
  const { data } = await http.get<ApiResponse<LoginResponse>>('/api/auth/me')
  return data.data
}

export async function logout() {
  await http.post<ApiResponse<string>>('/api/auth/logout')
  localStorage.removeItem('nasdaq-dca-token')
}

export async function updateEmail(email: string) {
  const { data } = await http.post<ApiResponse<LoginResponse>>('/api/auth/email', { email })
  return data.data
}

export async function createUser(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<LoginResponse>>('/api/auth/users', payload)
  return data.data
}

export async function getUsers() {
  const { data } = await http.get<ApiResponse<UserAccount[]>>('/api/auth/users')
  return data.data
}

export async function getSummary() {
  const { data } = await http.get<ApiResponse<DashboardSummary>>('/api/dashboard/summary')
  return data.data
}

export async function getPrices(symbol = 'QQQ') {
  const { data } = await http.get<ApiResponse<DailyPrice[]>>('/api/market/prices', { params: { symbol } })
  return data.data
}

export async function getFundNav(code: string) {
  const { data } = await http.get<ApiResponse<FundNav[]>>(`/api/funds/${code}/nav`)
  return data.data
}

export async function getCurrentFund() {
  const { data } = await http.get<ApiResponse<FundWatchConfig | null>>('/api/config/funds/current')
  return data.data
}

export async function getAlertHistory() {
  const { data } = await http.get<ApiResponse<AlertEvent[]>>('/api/alerts/history')
  return data.data
}

export async function getMailLogs() {
  const { data } = await http.get<ApiResponse<MailSendLog[]>>('/api/config/email/logs')
  return data.data
}

export async function getCurrentAlertRule() {
  const { data } = await http.get<ApiResponse<AlertRule | null>>('/api/config/alert-rules/current')
  return data.data
}

export async function getFuturesRealtime() {
  const { data } = await http.get<ApiResponse<FuturesQuote>>('/api/futures/nasdaq/realtime')
  return data.data
}

export async function getFuturesHistory() {
  const { data } = await http.get<ApiResponse<FuturesQuote[]>>('/api/futures/nasdaq/history')
  return data.data
}

export async function syncFuturesNow() {
  const { data } = await http.post<ApiResponse<FuturesQuote>>('/api/futures/nasdaq/sync-now')
  return data.data
}

export async function syncDailyNow() {
  const { data } = await http.post<ApiResponse<number>>('/api/jobs/sync-now')
  return data.data
}

export async function saveFund(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<unknown>>('/api/config/funds', payload)
  return data
}

export async function saveRule(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<unknown>>('/api/config/alert-rules', payload)
  return data
}

export async function saveEmail(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<unknown>>('/api/config/email', payload)
  return data
}

export async function testEmail() {
  const { data } = await http.post<ApiResponse<string>>('/api/config/email/test')
  return data
}
