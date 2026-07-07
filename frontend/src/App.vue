<template>
  <main v-if="!user" class="login-shell">
    <section class="login-panel">
      <p class="eyebrow">Nasdaq DCA</p>
      <h1>登录定投助手</h1>
      <p class="login-hint">默认账号 admin，初始密码 admin123456。登录后请尽快修改。</p>
      <form class="form" @submit.prevent="submitLogin">
        <label>账号<input v-model="loginForm.username" autocomplete="username" /></label>
        <label>密码<input v-model="loginForm.password" type="password" autocomplete="current-password" /></label>
        <button class="primary" type="submit">登录</button>
      </form>
      <p v-if="errorMessage" class="error-text">{{ errorMessage }}</p>
    </section>
  </main>

  <main v-else class="shell">
    <header class="topbar">
      <div>
        <p class="eyebrow">Nasdaq DCA</p>
        <h1>纳指定投助手</h1>
      </div>
      <button class="icon-button" type="button" title="刷新" @click="loadData">↻</button>
    </header>

    <section v-if="errorMessage" class="error-banner">{{ errorMessage }}</section>

    <section v-if="activeTab === 'dashboard'" class="page">
      <div v-if="summary" class="status-card">
        <div>
          <p class="muted">最新交易日</p>
          <strong>{{ summary.latestPrice.tradeDate }}</strong>
        </div>
        <div class="drawdown-value">{{ percent(summary.primaryDrawdown.drawdownRate) }}</div>
        <div>
          <p class="muted">触发档位</p>
          <strong>{{ summary.primaryDrawdown.triggerThreshold ? percent(summary.primaryDrawdown.triggerThreshold) : '未触发' }}</strong>
        </div>
      </div>

      <section v-if="futures" class="futures-strip" :class="{ failed: futures.fetchStatus === 'FAILED' }">
        <div class="futures-head">
          <div>
            <span>纳指期货 {{ futures.symbol }}</span>
            <strong>{{ money(futures.regularMarketPrice, '$') }}</strong>
          </div>
          <small :class="futures.fetchStatus === 'FAILED' ? 'bad' : 'ok'">
            {{ futures.fetchStatus === 'FAILED' ? '刷新失败' : `已更新 ${timeText(futures.createdAt)}` }}
          </small>
        </div>
        <div class="futures-grid">
          <div>
            <span>昨日收盘</span>
            <strong>{{ money(futures.previousClose, '$') }}</strong>
          </div>
          <div :class="futures.dayChange >= 0 ? 'up' : 'down'">
            <span>今日涨跌</span>
            <strong>{{ signedMoney(futures.dayChange, '$') }}</strong>
            <small>{{ percent(futures.dayChangeRate) }}</small>
          </div>
          <div>
            <span>52周高点回撤</span>
            <strong>{{ percent(futures.drawdownFromHigh) }}</strong>
          </div>
        </div>
        <small v-if="futures.errorMessage" class="bad">{{ futures.errorMessage }}</small>
        <small v-else>{{ futures.shortName || 'Yahoo Finance NQ=F' }}</small>
      </section>

      <div v-if="summary" class="metric-grid">
        <article class="metric-card">
          <span>QQQ 收盘</span>
          <strong>{{ money(summary.latestPrice.closePrice, '$') }}</strong>
          <small>前高 {{ money(summary.primaryDrawdown.peakPrice, '$') }}</small>
        </article>
        <article class="metric-card">
          <span>基金估算净值</span>
          <strong>{{ summary.latestNav.estimatedNav.toFixed(4) }}</strong>
          <small>本地记录/估算</small>
        </article>
        <article class="metric-card">
          <span>建议追加</span>
          <strong>{{ money(summary.projection.addAmount, '¥') }}</strong>
          <small>日投 {{ money(summary.projection.dailyAmount, '¥') }}</small>
        </article>
        <article class="metric-card">
          <span>多买份额</span>
          <strong>{{ summary.projection.extraShares.toFixed(4) }}</strong>
          <small>回前高多赚 {{ money(summary.projection.extraProfitToPeak, '¥') }}</small>
        </article>
      </div>

      <section class="button-row">
        <button class="primary" type="button" @click="submitDailySync">立即同步 QQQ</button>
        <button type="button" :disabled="futuresLoading" @click="submitFuturesSync">
          {{ futuresLoading ? '刷新中...' : '刷新期货' }}
        </button>
      </section>

      <section v-if="summary" class="panel">
        <div class="panel-title">
          <h2>价格与回撤</h2>
          <span>Alpha Vantage 收盘信号</span>
        </div>
        <div ref="chartEl" class="chart"></div>
      </section>

      <section v-if="summary" class="compare">
        <article>
          <span>不追加</span>
          <strong>{{ summary.projection.baseShares.toFixed(4) }}</strong>
          <small>仅按日定投金额估算</small>
        </article>
        <article class="accent">
          <span>追加后</span>
          <strong>{{ summary.projection.totalSharesWithAdd.toFixed(4) }}</strong>
          <small>多 {{ summary.projection.extraShares.toFixed(4) }} 份</small>
        </article>
      </section>

      <p v-if="summary" class="notice">{{ summary.riskNotice }}</p>
    </section>

    <section v-if="activeTab === 'futures'" class="page">
      <section class="panel">
        <div class="panel-title">
          <h2>纳指期货实时参考</h2>
          <span>每 60 秒刷新</span>
        </div>
        <div v-if="futures" class="futures-detail">
          <div><span>今日价格</span><strong>{{ money(futures.regularMarketPrice, '$') }}</strong></div>
          <div><span>昨日收盘</span><strong>{{ money(futures.previousClose, '$') }}</strong></div>
          <div :class="futures.dayChange >= 0 ? 'up' : 'down'"><span>今日涨跌</span><strong>{{ signedMoney(futures.dayChange, '$') }} / {{ percent(futures.dayChangeRate) }}</strong></div>
          <div><span>日高/日低</span><strong>{{ money(futures.dayHigh, '$') }} / {{ money(futures.dayLow, '$') }}</strong></div>
          <div><span>52周高/低</span><strong>{{ money(futures.fiftyTwoWeekHigh, '$') }} / {{ money(futures.fiftyTwoWeekLow, '$') }}</strong></div>
          <div><span>52周高点回撤</span><strong>{{ percent(futures.drawdownFromHigh) }}</strong></div>
          <div><span>低点反弹</span><strong>{{ percent(futures.reboundFromLow) }}</strong></div>
        </div>
        <p class="notice">NQ=F 只作为未开盘和盘中方向参考，不直接触发正式加仓邮件。</p>
      </section>
      <section class="panel">
        <div class="panel-title">
          <h2>快照趋势</h2>
          <span>{{ futuresHistory.length }} 条</span>
        </div>
        <div ref="futuresChartEl" class="chart"></div>
      </section>
    </section>

    <section v-if="activeTab === 'fund'" class="page">
      <section class="panel">
        <div class="panel-title">
          <h2>基金配置</h2>
          <span>{{ summary?.fundName || '本地配置' }}</span>
        </div>
        <p class="notice">当前净值来自本地记录/估算，不是实时基金平台净值。添加基金用于定投金额和份额测算，不会自动抓取净值。</p>
        <form class="form" @submit.prevent="submitFund">
          <label>基金代码<input v-model="fundForm.fundCode" /></label>
          <label>基金名称<input v-model="fundForm.fundName" /></label>
          <label>日定投金额<input v-model.number="fundForm.dailyAmount" type="number" min="1" /></label>
          <label>申购费率<input v-model.number="fundForm.feeRate" type="number" step="0.0001" min="0" /></label>
          <label>确认天数<input v-model.number="fundForm.confirmDays" type="number" min="1" /></label>
          <button class="primary" type="submit">保存基金</button>
        </form>
      </section>
    </section>

    <section v-if="activeTab === 'strategy'" class="page">
      <section class="panel">
        <div class="panel-title"><h2>回撤策略</h2><span>收盘后一次</span></div>
        <div class="rule-list">
          <form v-for="rule in rules" :key="rule.thresholdRate" class="rule-row" @submit.prevent="submitRule(rule)">
            <strong>{{ percent(rule.thresholdRate) }}</strong>
            <input v-model.number="rule.addAmount" type="number" min="0" />
            <input v-model.number="rule.cooldownDays" type="number" min="1" />
            <label class="switch"><input v-model="rule.enabled" type="checkbox" />启用</label>
            <button type="submit">保存</button>
          </form>
        </div>
      </section>
    </section>

    <section v-if="activeTab === 'email'" class="page">
      <section class="panel">
        <div class="panel-title"><h2>邮箱配置</h2><span>授权码不回显</span></div>
        <form class="form" @submit.prevent="submitEmail">
          <label>SMTP Host<input v-model="emailForm.smtpHost" placeholder="smtp.qq.com" /></label>
          <label>端口<input v-model.number="emailForm.smtpPort" type="number" /></label>
          <label>账号<input v-model="emailForm.username" /></label>
          <label>授权码<input v-model="emailForm.password" type="password" /></label>
          <label>发件人<input v-model="emailForm.sender" /></label>
          <label class="switch"><input v-model="emailForm.tlsEnabled" type="checkbox" />启用 TLS</label>
          <div class="button-row">
            <button class="primary" type="submit">保存邮箱</button>
            <button type="button" @click="submitTestEmail">发送测试</button>
          </div>
        </form>
      </section>
    </section>

    <section v-if="activeTab === 'history'" class="page">
      <article v-for="event in alerts" :key="event.id" class="history-item">
        <div><strong>{{ percent(event.thresholdRate) }} 档提醒</strong><span>{{ event.tradeDate }} · {{ event.symbol }}</span></div>
        <div><b>{{ money(event.addAmount, '¥') }}</b><small :class="event.mailStatus === 'SENT' ? 'ok' : 'bad'">{{ event.mailStatus }}</small></div>
        <p v-if="event.errorMessage">{{ event.errorMessage }}</p>
      </article>
    </section>

    <section v-if="activeTab === 'mine'" class="page">
      <section class="panel">
        <div class="panel-title"><h2>我的</h2><span>{{ user.nickname }}</span></div>
        <div class="profile-list">
          <p>账号：{{ user.username }}</p>
          <p>邮箱：{{ user.email }}</p>
          <p>最近登录：{{ user.lastLoginAt || '首次登录' }}</p>
        </div>
        <button class="primary" type="button" @click="submitLogout">退出登录</button>
      </section>
    </section>

    <nav class="tabs">
      <button v-for="tab in tabs" :key="tab.key" :class="{ active: activeTab === tab.key }" @click="activeTab = tab.key">
        <span>{{ tab.icon }}</span>{{ tab.label }}
      </button>
    </nav>
  </main>
</template>

<script setup lang="ts">
import * as echarts from 'echarts'
import { nextTick, onMounted, ref, watch } from 'vue'
import {
  getAlertHistory,
  getFuturesHistory,
  getFuturesRealtime,
  getPrices,
  getSummary,
  login,
  logout,
  me,
  saveEmail,
  saveFund,
  saveRule,
  syncDailyNow,
  syncFuturesNow,
  testEmail,
  type AlertEvent,
  type DashboardSummary,
  type DailyPrice,
  type FuturesQuote,
  type LoginResponse
} from './api'

const tabs = [
  { key: 'dashboard', label: '首页', icon: '⌂' },
  { key: 'futures', label: '期货', icon: '↯' },
  { key: 'fund', label: '基金', icon: '◫' },
  { key: 'strategy', label: '策略', icon: '◎' },
  { key: 'email', label: '邮箱', icon: '✉' },
  { key: 'history', label: '历史', icon: '≡' },
  { key: 'mine', label: '我的', icon: '●' }
] as const

const activeTab = ref<(typeof tabs)[number]['key']>('dashboard')
const user = ref<LoginResponse | null>(null)
const summary = ref<DashboardSummary | null>(null)
const prices = ref<DailyPrice[]>([])
const futures = ref<FuturesQuote | null>(null)
const futuresHistory = ref<FuturesQuote[]>([])
const alerts = ref<AlertEvent[]>([])
const errorMessage = ref('')
const futuresLoading = ref(false)
const chartEl = ref<HTMLElement | null>(null)
const futuresChartEl = ref<HTMLElement | null>(null)
let futuresTimer: number | undefined

const loginForm = ref({ username: 'admin', password: 'admin123456' })
const fundForm = ref({ userId: 1, fundCode: '161130', fundName: '易方达纳斯达克100ETF联接人民币A', dailyAmount: 50, feeRate: 0.0015, confirmDays: 1, alertEnabled: true })
const rules = ref([
  { userId: 1, thresholdRate: 0.05, addAmount: 50, cooldownDays: 7, enabled: true },
  { userId: 1, thresholdRate: 0.1, addAmount: 100, cooldownDays: 7, enabled: true },
  { userId: 1, thresholdRate: 0.15, addAmount: 200, cooldownDays: 7, enabled: true },
  { userId: 1, thresholdRate: 0.2, addAmount: 300, cooldownDays: 7, enabled: true },
  { userId: 1, thresholdRate: 0.3, addAmount: 500, cooldownDays: 7, enabled: true }
])
const emailForm = ref({ userId: 1, smtpHost: '', smtpPort: 587, username: '', password: '', tlsEnabled: true, sender: '' })

async function submitLogin() {
  errorMessage.value = ''
  try {
    const result = await login(loginForm.value.username, loginForm.value.password)
    if (result.token) localStorage.setItem('nasdaq-dca-token', result.token)
    user.value = result
    await loadData()
    startFuturesTimer()
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '登录失败'
  }
}

async function loadData() {
  errorMessage.value = ''
  try {
    summary.value = await getSummary()
    prices.value = await getPrices(summary.value.symbol)
    futures.value = await getFuturesRealtime()
    futuresHistory.value = await getFuturesHistory()
    alerts.value = await getAlertHistory()
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '数据加载失败，请先同步真实行情'
  }
  await nextTick()
  renderChart()
  renderFuturesChart()
}

async function loadFuturesOnly() {
  try {
    futures.value = await getFuturesRealtime()
    futuresHistory.value = await getFuturesHistory()
    await nextTick()
    renderFuturesChart()
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '期货行情刷新失败'
  }
}

function renderChart() {
  if (!chartEl.value || prices.value.length === 0 || !summary.value) return
  echarts.dispose(chartEl.value)
  const chart = echarts.init(chartEl.value)
  chart.setOption({
    grid: { left: 34, right: 14, top: 20, bottom: 32 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: prices.value.map((item) => item.tradeDate), axisTick: { show: false } },
    yAxis: { type: 'value', scale: true, splitLine: { lineStyle: { color: '#edf0f5' } } },
    series: [
      { name: '收盘价', type: 'line', smooth: true, symbolSize: 6, lineStyle: { color: '#007aff', width: 3 }, areaStyle: { color: 'rgba(0,122,255,0.08)' }, data: prices.value.map((item) => item.closePrice) },
      { name: '前高', type: 'line', symbol: 'none', lineStyle: { color: '#8e8e93', type: 'dashed' }, data: prices.value.map(() => summary.value?.primaryDrawdown.peakPrice) }
    ]
  })
}

function renderFuturesChart() {
  if (!futuresChartEl.value || futuresHistory.value.length === 0) return
  echarts.dispose(futuresChartEl.value)
  const chart = echarts.init(futuresChartEl.value)
  const rows = [...futuresHistory.value].reverse()
  chart.setOption({
    grid: { left: 42, right: 12, top: 20, bottom: 34 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: rows.map((item) => timeText(item.createdAt)), axisLabel: { hideOverlap: true } },
    yAxis: { type: 'value', scale: true },
    series: [{ type: 'line', smooth: true, lineStyle: { color: '#34c759', width: 3 }, data: rows.map((item) => item.regularMarketPrice) }]
  })
}

async function submitDailySync() {
  await syncDailyNow()
  await loadData()
}

async function submitFuturesSync() {
  if (futuresLoading.value) return
  futuresLoading.value = true
  errorMessage.value = ''
  try {
    const latest = await syncFuturesNow()
    futures.value = latest
    futuresHistory.value = await getFuturesHistory()
    if (latest.fetchStatus === 'FAILED') {
      errorMessage.value = latest.errorMessage || '期货行情刷新失败'
    }
    await nextTick()
    renderFuturesChart()
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '期货行情刷新失败'
  } finally {
    futuresLoading.value = false
  }
}

async function submitFund() { await saveFund(fundForm.value); await loadData() }
async function submitRule(rule: Record<string, unknown>) { await saveRule(rule); await loadData() }
async function submitEmail() { await saveEmail(emailForm.value) }
async function submitTestEmail() { await testEmail() }
async function submitLogout() { await logout(); user.value = null; if (futuresTimer) window.clearInterval(futuresTimer) }

function startFuturesTimer() {
  if (futuresTimer) window.clearInterval(futuresTimer)
  futuresTimer = window.setInterval(loadFuturesOnly, 60000)
}

function percent(value: number | null | undefined) { return `${(((value || 0) * 100)).toFixed(2)}%` }
function money(value: number | null | undefined, prefix: string) { return `${prefix}${Number(value || 0).toFixed(2)}` }
function signedMoney(value: number | null | undefined, prefix: string) {
  const numberValue = Number(value || 0)
  const sign = numberValue > 0 ? '+' : ''
  return `${sign}${prefix}${numberValue.toFixed(2)}`
}
function timeText(value?: string) { return value ? new Date(value).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : '-' }

watch(activeTab, async () => {
  await nextTick()
  if (activeTab.value === 'dashboard') renderChart()
  if (activeTab.value === 'futures') renderFuturesChart()
})

onMounted(async () => {
  const token = localStorage.getItem('nasdaq-dca-token')
  if (!token) return
  try {
    user.value = await me()
    await loadData()
    startFuturesTimer()
  } catch {
    localStorage.removeItem('nasdaq-dca-token')
  }
})
</script>

<style scoped>
:global(*) {
  box-sizing: border-box;
}

:global(body) {
  margin: 0;
  min-width: 320px;
  background: #f5f5f7;
  color: #1d1d1f;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
}

button,
input {
  font: inherit;
}

.login-shell,
.shell {
  min-height: 100vh;
  background: #f5f5f7;
}

.login-shell {
  display: grid;
  place-items: center;
  padding: 24px 16px;
}

.login-panel,
.panel,
.status-card,
.metric-card,
.compare article,
.history-item,
.futures-strip {
  border: 1px solid #e6e8ee;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 6px 18px rgba(29, 29, 31, 0.04);
}

.login-panel {
  width: min(100%, 390px);
  padding: 24px;
}

.login-panel h1,
.topbar h1,
.panel-title h2 {
  margin: 0;
  letter-spacing: 0;
}

.login-panel h1 {
  font-size: 26px;
}

.login-hint,
.notice,
.muted,
small,
.panel-title span,
.history-item span {
  color: #6e6e73;
}

.login-hint,
.notice {
  line-height: 1.55;
}

.shell {
  max-width: 860px;
  margin: 0 auto;
  padding: 18px 14px 86px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.topbar h1 {
  font-size: 24px;
}

.eyebrow {
  margin: 0 0 4px;
  color: #007aff;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
}

.icon-button {
  width: 40px;
  height: 40px;
  border-radius: 999px;
  border: 1px solid #d7dbe4;
  background: #ffffff;
  color: #007aff;
  font-size: 20px;
}

.page {
  display: grid;
  gap: 12px;
}

.status-card {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 10px;
  padding: 16px;
}

.drawdown-value {
  color: #ff3b30;
  font-size: 30px;
  font-weight: 800;
}

.metric-grid,
.futures-detail,
.compare {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.metric-card,
.compare article,
.panel,
.history-item,
.futures-strip {
  padding: 14px;
}

.metric-card,
.compare article,
.futures-detail div,
.profile-list p {
  display: grid;
  gap: 5px;
}

.metric-card span,
.compare span,
.futures-detail span,
.futures-strip span {
  color: #6e6e73;
  font-size: 12px;
}

.metric-card strong,
.compare strong,
.futures-detail strong,
.futures-strip strong {
  font-size: 20px;
  word-break: break-word;
}

.futures-strip {
  display: grid;
  gap: 12px;
}

.futures-strip.failed {
  border-color: rgba(255, 59, 48, 0.28);
}

.futures-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.futures-head > div,
.futures-grid > div {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.futures-head strong {
  font-size: 24px;
}

.futures-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.futures-grid > div {
  min-height: 74px;
  border: 1px solid #edf0f5;
  border-radius: 8px;
  background: #fbfcff;
  padding: 10px;
}

.futures-grid small {
  color: inherit;
  font-weight: 700;
}

.panel-title,
.button-row,
.history-item,
.rule-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.panel-title {
  margin-bottom: 12px;
}

.panel-title h2 {
  font-size: 18px;
}

.chart {
  width: 100%;
  height: 260px;
}

.button-row {
  justify-content: flex-start;
  flex-wrap: wrap;
}

button {
  min-height: 40px;
  border: 1px solid #d7dbe4;
  border-radius: 8px;
  background: #ffffff;
  color: #1d1d1f;
  padding: 0 14px;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.58;
}

button.primary {
  border-color: #007aff;
  background: #007aff;
  color: #ffffff;
  font-weight: 700;
}

.form {
  display: grid;
  gap: 12px;
}

.form label,
.switch {
  display: grid;
  gap: 6px;
  color: #3a3a3c;
  font-size: 13px;
}

.form input,
.rule-row input {
  min-width: 0;
  height: 40px;
  border: 1px solid #d7dbe4;
  border-radius: 8px;
  background: #ffffff;
  padding: 0 10px;
}

.switch {
  grid-auto-flow: column;
  align-items: center;
  justify-content: start;
}

.switch input {
  width: 18px;
  height: 18px;
}

.rule-list {
  display: grid;
  gap: 10px;
}

.rule-row {
  border-bottom: 1px solid #edf0f5;
  padding-bottom: 10px;
}

.rule-row input {
  width: 86px;
}

.compare .accent,
.up {
  color: #34c759;
}

.down,
.bad {
  color: #ff3b30;
}

.ok {
  color: #34c759;
}

.notice,
.error-text,
.error-banner {
  margin: 0;
  font-size: 13px;
}

.error-text,
.error-banner {
  color: #ff3b30;
}

.error-banner {
  margin-bottom: 12px;
  border: 1px solid rgba(255, 59, 48, 0.2);
  border-radius: 8px;
  background: #fff4f4;
  padding: 10px 12px;
}

.history-item {
  align-items: flex-start;
}

.history-item p,
.profile-list p {
  margin: 0;
}

.tabs {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 10;
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  border-top: 1px solid #dfe3eb;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(16px);
}

.tabs button {
  display: grid;
  place-items: center;
  gap: 2px;
  min-width: 0;
  min-height: 58px;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: #6e6e73;
  padding: 5px 2px;
  font-size: 11px;
}

.tabs button span {
  font-size: 17px;
  line-height: 1;
}

.tabs button.active {
  color: #007aff;
  font-weight: 700;
}

@media (max-width: 420px) {
  .shell {
    padding-right: 10px;
    padding-left: 10px;
  }

  .status-card,
  .futures-strip,
  .futures-grid,
  .metric-grid,
  .futures-detail,
  .compare {
    grid-template-columns: 1fr;
  }

  .drawdown-value {
    font-size: 28px;
  }

  .rule-row {
    display: grid;
    grid-template-columns: 54px 1fr 1fr;
  }

  .rule-row .switch,
  .rule-row button {
    grid-column: span 3;
  }

  .rule-row input {
    width: 100%;
  }

  .chart {
    height: 238px;
  }
}
</style>
