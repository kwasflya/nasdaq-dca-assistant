<template>
  <main v-if="!user" class="login-shell">
    <section class="login-panel">
      <div class="login-hero">
        <p class="eyebrow">Nasdaq DCA</p>
        <h1>纳指定投助手</h1>
        <p class="login-hint">以账户隔离基金配置、策略和提醒，登录后查看今日定投决策。</p>
      </div>
      <div class="login-signal">
        <div><span>QQQ</span><strong>DCA</strong></div>
        <div><span>Risk</span><strong>1Y</strong></div>
        <div><span>Fund</span><strong>NAV</strong></div>
      </div>
      <form class="form" @submit.prevent="submitLogin">
        <label>账号<input v-model="loginForm.username" autocomplete="username" placeholder="输入账号" /></label>
        <label>密码<input v-model="loginForm.password" type="password" autocomplete="current-password" placeholder="输入密码" /></label>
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

    <section v-if="errorMessage && !configRequired" class="error-banner">{{ errorMessage }}</section>
    <div v-if="successMessage" class="toast" role="status" aria-live="polite" :aria-label="successMessage">
      <img class="toast-gif" :src="successGif" alt="" aria-hidden="true" />
    </div>

    <section v-if="activeTab === 'dashboard'" class="page">
      <section v-if="configRequired" class="panel empty-state">
        <span>基金配置</span>
        <h2>请先配置基金</h2>
        <p>新账户需要先保存自己的基金代码、定投金额和策略参数，首页才会计算净值和多买份额。</p>
        <button class="primary" type="button" @click="openSetting('fund')">去配置基金</button>
      </section>

      <section v-if="summary" class="market-card">
        <div class="market-head">
          <div>
            <span>最新交易日纳指信息</span>
            <strong>{{ summary.symbol }} · {{ summary.latestPrice.tradeDate }}</strong>
          </div>
          <div :class="['change-pill', latestChange >= 0 ? 'up' : 'down']">
            <b>{{ signedMoney(latestChange, '$') }}</b>
            <small>{{ signedPercent(latestChangeRate) }}</small>
          </div>
        </div>
        <div class="market-close">
          <span>最新收盘价</span>
          <strong>{{ money(summary.latestPrice.closePrice, '$') }}</strong>
          <small>较上一交易日 {{ previousPrice ? money(previousPrice.closePrice, '$') : '-' }}</small>
        </div>
        <div class="market-grid">
          <div><span>开盘价</span><strong>{{ money(summary.latestPrice.openPrice, '$') }}</strong></div>
          <div><span>最高价</span><strong>{{ money(summary.latestPrice.highPrice, '$') }}</strong></div>
          <div><span>最低价</span><strong>{{ money(summary.latestPrice.lowPrice, '$') }}</strong></div>
          <div><span>历史最高价</span><strong>{{ money(summary.primaryDrawdown.peakPrice, '$') }}</strong></div>
          <div><span>当前回撤</span><strong class="down">{{ percent(summary.primaryDrawdown.drawdownRate) }}</strong></div>
          <div><span>触发策略</span><strong>{{ summary.primaryDrawdown.triggerThreshold ? percent(summary.primaryDrawdown.triggerThreshold) : '未触发' }}</strong></div>
        </div>
      </section>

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
          <div :class="futures.drawdownFromHigh >= 0 ? 'up' : 'down'">
            <span>52周高点回撤</span>
            <strong>{{ percent(futures.drawdownFromHigh) }}</strong>
          </div>
        </div>
        <small v-if="futures.errorMessage" class="bad">{{ futures.errorMessage }}</small>
        <small v-else>{{ futures.shortName || 'Yahoo Finance NQ=F' }}</small>
      </section>

      <section v-if="summary" class="decision-card">
        <div class="panel-title">
          <h2>基金定投决策</h2>
          <span>{{ summary.fundName }}</span>
        </div>
        <div class="decision-grid">
          <div><span>最新单位净值</span><strong>{{ summary.latestNav.estimatedNav.toFixed(4) }}</strong><small>{{ summary.latestNav.navDate }}</small></div>
          <div><span>日定投金额</span><strong>{{ money(summary.projection.dailyAmount, '¥') }}</strong><small>按当前配置</small></div>
          <div><span>建议追加</span><strong>{{ money(summary.projection.addAmount, '¥') }}</strong><small>策略触发后执行</small></div>
          <div><span>预计多买份额</span><strong>{{ summary.projection.extraShares.toFixed(4) }}</strong><small>回前高多赚 {{ money(summary.projection.extraProfitToPeak, '¥') }}</small></div>
          <div>
            <span>不追加</span>
            <strong>{{ summary.projection.baseShares.toFixed(4) }}</strong>
            <small>仅按日定投金额估算</small>
          </div>
          <div class="accent">
            <span>追加后</span>
            <strong>{{ summary.projection.totalSharesWithAdd.toFixed(4) }}</strong>
            <small>多 {{ summary.projection.extraShares.toFixed(4) }} 份</small>
          </div>
        </div>
      </section>

      <section class="button-row">
        <button class="primary" type="button" :disabled="isActionLoading('daily')" @click="submitDailySync">
          {{ isActionLoading('daily') ? '同步中...' : '立即同步 QQQ' }}
        </button>
        <button type="button" :disabled="futuresLoading || isActionLoading('futures')" @click="submitFuturesSync">
          {{ futuresLoading || isActionLoading('futures') ? '刷新中...' : '刷新期货' }}
        </button>
      </section>

      <section v-if="summary" class="panel">
        <div class="panel-title">
          <h2>价格与回撤</h2>
          <span>Alpha Vantage 收盘信号</span>
        </div>
        <div ref="chartEl" class="chart"></div>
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
          <div :class="futures.drawdownFromHigh >= 0 ? 'up' : 'down'"><span>52周高点回撤</span><strong>{{ percent(futures.drawdownFromHigh) }}</strong></div>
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

    <section v-if="activeTab === 'settings'" class="page">
      <section v-if="settingsView === 'menu'" class="panel">
        <div class="panel-title"><h2>设置</h2><span>配置中心</span></div>
        <div class="settings-list">
          <button type="button" @click="settingsView = 'fund'">
            <span>基金配置</span>
            <strong>{{ fundForm.fundCode || '未配置' }}</strong>
          </button>
          <button type="button" @click="settingsView = 'strategy'">
            <span>回撤策略</span>
            <strong>{{ strategyForm.thresholdPercent }}%</strong>
          </button>
          <button type="button" @click="settingsView = 'email'">
            <span>邮箱设置</span>
            <strong>{{ emailForm.email || '未配置' }}</strong>
          </button>
        </div>
      </section>

      <section v-if="settingsView === 'fund'" class="panel">
        <div class="panel-title settings-title">
          <button class="icon-back" type="button" aria-label="返回设置" @click="settingsView = 'menu'">‹</button>
          <h2>基金配置</h2>
          <span>{{ summary?.fundName || '本地配置' }}</span>
        </div>
        <p class="notice">保存基金后会从天天基金按基金代码拉取最近净值，使用单位净值计算日定投和追加定投份额。</p>
        <form class="form" @submit.prevent="submitFund">
          <label>基金代码<input v-model="fundForm.fundCode" /></label>
          <label>基金名称<input v-model="fundForm.fundName" /></label>
          <label>日定投金额<input v-model.number="fundForm.dailyAmount" type="number" min="1" /></label>
          <label>申购费率<input v-model.number="fundForm.feeRate" type="number" step="0.0001" min="0" /></label>
          <label>确认天数<input v-model.number="fundForm.confirmDays" type="number" min="1" /></label>
          <button class="primary" type="submit" :disabled="isActionLoading('fund')">
            {{ isActionLoading('fund') ? '保存中...' : '保存基金' }}
          </button>
        </form>
      </section>

      <section v-if="settingsView === 'strategy'" class="panel">
        <div class="panel-title settings-title">
          <button class="icon-back" type="button" aria-label="返回设置" @click="settingsView = 'menu'">‹</button>
          <h2>回撤策略</h2>
          <span>自定义触发值</span>
        </div>
        <form class="form" @submit.prevent="submitStrategy">
          <label>触发回撤百分比<input v-model.number="strategyForm.thresholdPercent" type="number" min="0.1" step="0.1" /></label>
          <label>追加金额<input v-model.number="strategyForm.addAmount" type="number" min="0" /></label>
          <label>冷却天数<input v-model.number="strategyForm.cooldownDays" type="number" min="1" /></label>
          <label class="switch"><input v-model="strategyForm.enabled" type="checkbox" />启用策略</label>
          <button class="primary" type="submit" :disabled="isActionLoading('strategy')">
            {{ isActionLoading('strategy') ? '保存中...' : '保存策略' }}
          </button>
        </form>
      </section>

      <section v-if="settingsView === 'email'" class="panel">
        <div class="panel-title settings-title">
          <button class="icon-back" type="button" aria-label="返回设置" @click="settingsView = 'menu'">‹</button>
          <h2>邮箱配置</h2>
          <span>接收提醒</span>
        </div>
        <form class="form" @submit.prevent="submitEmail">
          <label>接收邮箱<input v-model="emailForm.email" type="email" placeholder="your-email@example.com" /></label>
          <p class="notice">提醒邮件将由系统邮箱统一发送到该地址。</p>
          <div class="button-row">
            <button class="primary" type="submit" :disabled="isActionLoading('email')">
              {{ isActionLoading('email') ? '保存中...' : '保存邮箱' }}
            </button>
            <button type="button" :disabled="isActionLoading('testEmail')" @click="submitTestEmail">
              {{ isActionLoading('testEmail') ? '发送中...' : '发送测试' }}
            </button>
          </div>
        </form>
      </section>
      <section v-if="settingsView === 'email'" class="panel">
        <div class="panel-title"><h2>发送记录</h2><span>{{ mailLogs.length }} 条</span></div>
        <div class="mail-log-list">
          <article v-for="log in mailLogs" :key="log.id">
            <div>
              <strong>{{ log.subject }}</strong>
              <span>{{ log.fromEmail }} → {{ log.toEmail }}</span>
            </div>
            <div>
              <b :class="log.sendStatus === 'SENT' ? 'ok' : 'bad'">{{ log.sendStatus === 'SENT' ? '已发送' : '失败' }}</b>
              <small>{{ log.sentAt ? timeText(log.sentAt) : timeText(log.createdAt) }}</small>
            </div>
            <p v-if="log.errorMessage">{{ log.errorMessage }}</p>
          </article>
          <p v-if="mailLogs.length === 0" class="notice">暂无邮件发送记录。</p>
        </div>
      </section>
    </section>

    <section v-if="activeTab === 'mine'" class="page">
      <section class="panel">
        <div class="panel-title"><h2>我的</h2><span>{{ user.adminFlag ? '管理员账户' : '家庭账户' }}</span></div>
        <div class="profile-list">
          <p><span>账号</span><strong>{{ user.username }}</strong></p>
          <p><span>昵称</span><strong>{{ user.nickname }}</strong></p>
          <p><span>邮箱</span><strong>{{ user.email }}</strong></p>
          <p><span>最近登录</span><strong>{{ user.lastLoginAt || '首次登录' }}</strong></p>
        </div>
        <div class="profile-actions">
          <button v-if="user.adminFlag" class="primary" type="button" @click="showCreateUser = !showCreateUser">
            {{ showCreateUser ? '收起新增账户' : '新增账户' }}
          </button>
          <button type="button" @click="submitLogout">退出登录</button>
        </div>
      </section>
      <section v-if="user.adminFlag && showCreateUser" class="panel">
        <div class="panel-title"><h2>新增账户</h2><span>普通家庭成员</span></div>
        <form class="form" @submit.prevent="submitCreateUser">
          <label>账号<input v-model="createUserForm.username" autocomplete="off" /></label>
          <label>昵称<input v-model="createUserForm.nickname" /></label>
          <label>邮箱<input v-model="createUserForm.email" type="email" /></label>
          <label>初始密码<input v-model="createUserForm.password" type="password" autocomplete="new-password" /></label>
          <div class="button-row">
            <button class="primary" type="submit" :disabled="isActionLoading('createUser')">
              {{ isActionLoading('createUser') ? '保存中...' : '保存账户' }}
            </button>
            <button type="button" @click="cancelCreateUser">取消</button>
          </div>
        </form>
        <p v-if="createUserMessage" class="notice">{{ createUserMessage }}</p>
      </section>
      <section v-if="user.adminFlag" class="panel">
        <div class="panel-title"><h2>账户列表</h2><span>{{ accounts.length }} 个账户</span></div>
        <div class="account-list">
          <article v-for="account in accounts" :key="account.id">
            <div>
              <strong>{{ account.nickname }}</strong>
              <span>{{ account.username }} · {{ account.email }}</span>
            </div>
            <div>
              <b>{{ account.adminFlag ? '管理员' : '普通用户' }}</b>
              <small>{{ account.enabled ? '已启用' : '已禁用' }}</small>
            </div>
            <p>最近登录：{{ account.lastLoginAt || '首次登录' }}</p>
          </article>
        </div>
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
import { computed, nextTick, ref, watch } from 'vue'
import successGif from './assets/success.gif'
import {
  createUser,
  getCurrentFund,
  getCurrentAlertRule,
  getFuturesHistory,
  getFuturesRealtime,
  getMailLogs,
  getPrices,
  getSummary,
  getUsers,
  login,
  logout,
  saveFund,
  saveRule,
  syncDailyNow,
  syncFuturesNow,
  testEmail,
  updateEmail,
  type DashboardSummary,
  type DailyPrice,
  type FundWatchConfig,
  type FuturesQuote,
  type LoginResponse,
  type MailSendLog,
  type UserAccount
} from './api'

const tabs = [
  { key: 'dashboard', label: '首页', icon: '⌂' },
  { key: 'futures', label: '期货', icon: '↯' },
  { key: 'settings', label: '设置', icon: '◎' },
  { key: 'mine', label: '我的', icon: '●' }
] as const

const activeTab = ref<(typeof tabs)[number]['key']>('dashboard')
const settingsView = ref<'menu' | 'fund' | 'strategy' | 'email'>('menu')
const user = ref<LoginResponse | null>(null)
const summary = ref<DashboardSummary | null>(null)
const prices = ref<DailyPrice[]>([])
const futures = ref<FuturesQuote | null>(null)
const futuresHistory = ref<FuturesQuote[]>([])
const mailLogs = ref<MailSendLog[]>([])
const errorMessage = ref('')
const futuresLoading = ref(false)
const chartEl = ref<HTMLElement | null>(null)
const futuresChartEl = ref<HTMLElement | null>(null)
let futuresTimer: number | undefined
const accounts = ref<UserAccount[]>([])
const activeAction = ref('')
const successMessage = ref('')
let successTimer: number | undefined

const previousPrice = computed(() => {
  if (!summary.value || prices.value.length < 2) return null
  const latestDate = summary.value.latestPrice.tradeDate
  const latestIndex = prices.value.findIndex((item) => item.tradeDate === latestDate)
  if (latestIndex > 0) return prices.value[latestIndex - 1]
  return prices.value[prices.value.length - 2] || null
})

const latestChange = computed(() => {
  if (!summary.value || !previousPrice.value) return 0
  return summary.value.latestPrice.closePrice - previousPrice.value.closePrice
})

const latestChangeRate = computed(() => {
  if (!previousPrice.value || previousPrice.value.closePrice === 0) return 0
  return latestChange.value / previousPrice.value.closePrice
})

const configRequired = computed(() => errorMessage.value === '请先配置基金')

localStorage.removeItem('nasdaq-dca-token')

function defaultFundForm() {
  return { userId: 1, fundCode: '161130', fundName: '易方达纳斯达克100ETF联接人民币A', dailyAmount: 50, feeRate: 0.0015, confirmDays: 1, alertEnabled: true }
}

function defaultStrategyForm() {
  return { userId: 1, thresholdPercent: 5, addAmount: 50, cooldownDays: 7, enabled: true }
}

function defaultEmailForm() {
  return { email: '' }
}

function defaultCreateUserForm() {
  return { username: '', nickname: '', email: '', password: '' }
}

function toFundForm(fund: FundWatchConfig) {
  return {
    userId: fund.userId,
    fundCode: fund.fundCode,
    fundName: fund.fundName,
    dailyAmount: Number(fund.dailyAmount),
    feeRate: Number(fund.feeRate),
    confirmDays: fund.confirmDays,
    alertEnabled: fund.alertEnabled
  }
}

const loginForm = ref({ username: '', password: '' })
const fundForm = ref(defaultFundForm())
const strategyForm = ref(defaultStrategyForm())
const emailForm = ref(defaultEmailForm())
const showCreateUser = ref(false)
const createUserMessage = ref('')
const createUserForm = ref(defaultCreateUserForm())

async function submitLogin() {
  resetUserScopedState()
  try {
    const result = await login(loginForm.value.username, loginForm.value.password)
    if (result.token) localStorage.setItem('nasdaq-dca-token', result.token)
    user.value = result
    emailForm.value = { email: result.email }
    await loadData()
    startFuturesTimer()
  } catch (error: any) {
    user.value = null
    localStorage.removeItem('nasdaq-dca-token')
    resetUserScopedState()
    errorMessage.value = error.response?.data?.message || '登录失败'
  }
}

function resetUserScopedState() {
  summary.value = null
  prices.value = []
  futures.value = null
  futuresHistory.value = []
  mailLogs.value = []
  accounts.value = []
  errorMessage.value = ''
  futuresLoading.value = false
  activeAction.value = ''
  successMessage.value = ''
  activeTab.value = 'dashboard'
  settingsView.value = 'menu'
  fundForm.value = defaultFundForm()
  strategyForm.value = defaultStrategyForm()
  emailForm.value = defaultEmailForm()
  showCreateUser.value = false
  createUserMessage.value = ''
  createUserForm.value = defaultCreateUserForm()
  if (futuresTimer) {
    window.clearInterval(futuresTimer)
    futuresTimer = undefined
  }
  if (successTimer) {
    window.clearTimeout(successTimer)
    successTimer = undefined
  }
}

async function loadData() {
  errorMessage.value = ''
  strategyForm.value = defaultStrategyForm()
  if (user.value) {
    emailForm.value = { email: user.value.email }
  }
  try {
    summary.value = await getSummary()
    prices.value = await getPrices(summary.value.symbol)
  } catch (error: any) {
    summary.value = null
    prices.value = []
    errorMessage.value = error.response?.data?.message || '数据加载失败，请先同步真实行情'
  }
  try {
    const currentFund = await getCurrentFund()
    if (currentFund) {
      fundForm.value = toFundForm(currentFund)
    }
  } catch (error: any) {
    if (!errorMessage.value) {
      errorMessage.value = error.response?.data?.message || '基金配置加载失败'
    }
  }
  try {
    const currentRule = await getCurrentAlertRule()
    if (currentRule) {
      strategyForm.value = {
        userId: currentRule.userId,
        thresholdPercent: Number((currentRule.thresholdRate * 100).toFixed(2)),
        addAmount: currentRule.addAmount,
        cooldownDays: currentRule.cooldownDays,
        enabled: currentRule.enabled
      }
    }
  } catch (error: any) {
    if (!errorMessage.value) {
      errorMessage.value = error.response?.data?.message || '策略加载失败'
    }
  }
  try {
    futures.value = await getFuturesRealtime()
    futuresHistory.value = await getFuturesHistory()
  } catch (error: any) {
    if (!errorMessage.value) {
      errorMessage.value = error.response?.data?.message || '期货行情刷新失败'
    }
  }
  if (user.value?.adminFlag) {
    await loadUsers()
  }
  await loadMailLogs()
  await nextTick()
  renderChart()
  renderFuturesChart()
}

function isActionLoading(action: string) {
  return activeAction.value === action
}

function showSuccess(message: string) {
  successMessage.value = message
  if (successTimer) window.clearTimeout(successTimer)
  successTimer = window.setTimeout(() => {
    successMessage.value = ''
    successTimer = undefined
  }, 1800)
}

async function withAction(action: string, success: string, task: () => Promise<void>) {
  if (activeAction.value) return
  activeAction.value = action
  errorMessage.value = ''
  try {
    await task()
    showSuccess(success)
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '操作失败'
  } finally {
    activeAction.value = ''
  }
}

async function loadUsers() {
  try {
    accounts.value = await getUsers()
  } catch (error: any) {
    if (!errorMessage.value) {
      errorMessage.value = error.response?.data?.message || '账户列表加载失败'
    }
  }
}

async function loadMailLogs() {
  try {
    mailLogs.value = await getMailLogs()
  } catch (error: any) {
    if (!errorMessage.value) {
      errorMessage.value = error.response?.data?.message || '邮件记录加载失败'
    }
  }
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
    grid: { left: 4, right: 4, top: 12, bottom: 8, containLabel: false },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: prices.value.map((item) => item.tradeDate), show: false },
    yAxis: { type: 'value', scale: true, show: false },
    series: [
      { name: '收盘价', type: 'line', smooth: true, symbol: 'none', lineStyle: { color: '#111111', width: 1.5 }, data: prices.value.map((item) => item.closePrice) },
      { name: '前高', type: 'line', symbol: 'none', lineStyle: { color: '#999999', width: 1, type: 'dashed' }, data: prices.value.map(() => summary.value?.primaryDrawdown.peakPrice) }
    ]
  })
}

function renderFuturesChart() {
  if (!futuresChartEl.value || futuresHistory.value.length === 0) return
  echarts.dispose(futuresChartEl.value)
  const chart = echarts.init(futuresChartEl.value)
  const rows = [...futuresHistory.value].reverse()
  chart.setOption({
    grid: { left: 4, right: 4, top: 12, bottom: 8, containLabel: false },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: rows.map((item) => timeText(item.createdAt)), show: false },
    yAxis: { type: 'value', scale: true, show: false },
    series: [{ type: 'line', smooth: true, symbol: 'none', lineStyle: { color: '#111111', width: 1.5 }, data: rows.map((item) => item.regularMarketPrice) }]
  })
}

async function submitDailySync() {
  await withAction('daily', 'QQQ 已同步', async () => {
    await syncDailyNow()
    await loadData()
  })
}

async function submitFuturesSync() {
  if (futuresLoading.value || activeAction.value) return
  futuresLoading.value = true
  activeAction.value = 'futures'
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
    if (latest.fetchStatus !== 'FAILED') {
      showSuccess('期货已刷新')
    }
  } catch (error: any) {
    errorMessage.value = error.response?.data?.message || '期货行情刷新失败'
  } finally {
    futuresLoading.value = false
    activeAction.value = ''
  }
}

async function submitFund() {
  await withAction('fund', '基金已保存', async () => {
    await saveFund(fundForm.value)
    await loadData()
  })
}
async function submitStrategy() {
  await withAction('strategy', '策略已保存', async () => {
    await saveRule({
      userId: strategyForm.value.userId,
      thresholdRate: Number((strategyForm.value.thresholdPercent / 100).toFixed(6)),
      addAmount: strategyForm.value.addAmount,
      cooldownDays: strategyForm.value.cooldownDays,
      enabled: strategyForm.value.enabled
    })
    await loadData()
  })
}
async function submitEmail() {
  await withAction('email', '邮箱已保存', async () => {
    const updated = await updateEmail(emailForm.value.email)
    user.value = {
      ...updated,
      token: user.value?.token || updated.token
    }
    emailForm.value = { email: updated.email }
  })
}
async function submitTestEmail() {
  await withAction('testEmail', '测试邮件已发送', async () => {
    await testEmail()
    await loadMailLogs()
  })
}
async function submitLogout() {
  await logout()
  localStorage.removeItem('nasdaq-dca-token')
  user.value = null
  resetUserScopedState()
}
async function submitCreateUser() {
  createUserMessage.value = ''
  await withAction('createUser', '账户已创建', async () => {
    await createUser(createUserForm.value)
    createUserForm.value = defaultCreateUserForm()
    createUserMessage.value = '账户已创建'
    await loadUsers()
  })
}

function cancelCreateUser() {
  showCreateUser.value = false
  createUserMessage.value = ''
  createUserForm.value = defaultCreateUserForm()
}

function openSetting(view: 'fund' | 'strategy' | 'email') {
  activeTab.value = 'settings'
  settingsView.value = view
}

function startFuturesTimer() {
  if (futuresTimer) window.clearInterval(futuresTimer)
  futuresTimer = window.setInterval(loadFuturesOnly, 60000)
}

function percent(value: number | null | undefined) { return `${(((value || 0) * 100)).toFixed(2)}%` }
function signedPercent(value: number | null | undefined) {
  const numberValue = Number(value || 0)
  const sign = numberValue > 0 ? '+' : ''
  return `${sign}${(numberValue * 100).toFixed(2)}%`
}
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
  if (activeTab.value !== 'settings') settingsView.value = 'menu'
})

</script>

<style scoped>
:global(*) {
  box-sizing: border-box;
}

:global(body) {
  margin: 0;
  min-width: 320px;
  background: #ffffff;
  color: #111111;
  font-family: "Inter", "PingFang SC", "Helvetica Neue", Arial, sans-serif;
}

button,
input {
  font: inherit;
}

.login-shell,
.shell {
  min-height: 100vh;
  background: #ffffff;
}

.login-shell {
  display: grid;
  place-items: center;
  position: relative;
  overflow: hidden;
  padding: 24px;
}

.login-shell::before,
.login-shell::after {
  position: absolute;
  content: "";
  pointer-events: none;
}

.login-shell::before {
  top: 18%;
  right: 24px;
  left: 0;
  height: 1px;
  background: #eeeeee;
}

.login-shell::after {
  right: 0;
  bottom: 18%;
  left: 24px;
  height: 1px;
  background: #eeeeee;
}

.login-panel,
.panel,
.status-card,
.market-card,
.decision-card,
.metric-card,
.futures-strip {
  border: 1px solid #f3f3f3;
  border-radius: 20px;
  background: #ffffff;
  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.04);
}

.login-panel {
  width: min(100%, 390px);
  position: relative;
  z-index: 1;
  display: grid;
  gap: 24px;
  padding: 28px;
}

.login-panel h1,
.topbar h1,
.panel-title h2 {
  margin: 0;
  letter-spacing: 0;
}

.login-panel h1 {
  color: #111111;
  font-size: 36px;
  font-weight: 700;
  line-height: 1.08;
}

.login-hint,
.notice,
.muted,
small,
.panel-title span {
  color: #6e6e73;
}

.login-hint,
.notice {
  line-height: 1.55;
}

.login-hero {
  display: grid;
  gap: 10px;
}

.login-hero .eyebrow {
  margin-bottom: 0;
}

.login-signal {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  border-top: 1px solid #eeeeee;
  border-bottom: 1px solid #eeeeee;
}

.login-signal div {
  display: grid;
  gap: 6px;
  padding: 16px 0;
}

.login-signal div + div {
  border-left: 1px solid #eeeeee;
  padding-left: 16px;
}

.login-signal span {
  color: #999999;
  font-size: 12px;
}

.login-signal strong {
  color: #111111;
  font-size: 18px;
  font-weight: 600;
}

.shell {
  max-width: 860px;
  margin: 0 auto;
  padding: 20px 24px 104px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 22px;
}

.topbar h1 {
  color: #111111;
  font-size: 30px;
  font-weight: 700;
  line-height: 1.12;
}

.eyebrow {
  margin: 0 0 4px;
  color: #999999;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
}

.icon-button {
  width: 46px;
  height: 46px;
  border-radius: 16px;
  border: 1px solid #f3f3f3;
  background: #ffffff;
  color: #111111;
  font-size: 18px;
}

.page {
  display: grid;
  gap: 24px;
}

.status-card {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 10px;
  padding: 16px;
}

.market-card,
.decision-card {
  display: grid;
  gap: 24px;
  padding: 24px;
}

.market-head {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: start;
  gap: 16px;
}

.market-head > div:first-child,
.market-close,
.decision-grid > div {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.market-head span,
.market-close span,
.market-grid span,
.decision-grid span {
  color: #999999;
  font-size: 14px;
}

.market-head strong {
  color: #111111;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.15;
  white-space: nowrap;
}

.change-pill {
  min-width: 96px;
  border: 1px solid currentColor;
  border-radius: 16px;
  padding: 8px 12px;
  text-align: right;
}

.change-pill b {
  font-size: 18px;
  line-height: 1.25;
}

.change-pill b,
.change-pill small {
  display: block;
}

.market-close {
  border-top: 1px solid #eeeeee;
  border-bottom: 1px solid #eeeeee;
  padding: 24px 0;
}

.market-close strong {
  color: #111111;
  font-size: 48px;
  font-weight: 700;
  line-height: 1.05;
}

.market-grid,
.decision-grid {
  display: grid;
  gap: 0;
}

.market-grid::before {
  content: "今日行情";
  color: #111111;
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 8px;
}

.market-grid > div,
.futures-grid > div,
.decision-grid > div {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 16px;
  min-height: 52px;
  border-bottom: 1px solid #eeeeee;
  padding: 16px 0;
}

.market-grid > div:last-child,
.futures-grid > div:last-child,
.decision-grid > div:last-child {
  border-bottom: 0;
}

.market-grid small,
.decision-grid small {
  grid-column: 1 / -1;
  justify-self: end;
  text-align: right;
  margin-top: -6px;
}

.market-grid strong,
.decision-grid strong {
  color: #111111;
  font-size: 22px;
  font-weight: 600;
  white-space: nowrap;
}

.drawdown-value {
  color: #d93a3a;
  font-size: 30px;
  font-weight: 800;
}

.metric-grid,
.futures-detail {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.metric-card,
.panel,
.futures-strip {
  padding: 24px;
}

.metric-card,
.futures-detail div {
  display: grid;
  gap: 8px;
}

.metric-card span,
.futures-detail span,
.futures-strip span {
  color: #999999;
  font-size: 14px;
}

.metric-card strong,
.futures-detail strong,
.futures-strip strong {
  color: #111111;
  font-size: 22px;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.futures-detail .up strong,
.futures-detail .up small,
.futures-grid .up strong,
.futures-grid .up small {
  color: #d93a3a;
}

.futures-detail .down strong,
.futures-detail .down small,
.futures-grid .down strong,
.futures-grid .down small {
  color: #00a15c;
}

.futures-strip {
  display: grid;
  gap: 28px;
}

.futures-strip.failed {
  border-color: rgba(217, 58, 58, 0.28);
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
  font-size: 40px;
  font-weight: 700;
}

.futures-grid {
  display: grid;
  gap: 0;
}

.futures-grid small {
  color: inherit;
  font-weight: 700;
}

.panel-title,
.button-row,
.rule-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.panel-title {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-items: start;
  gap: 12px;
  margin-bottom: 24px;
}

.panel-title h2 {
  color: #111111;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.2;
  white-space: nowrap;
}

.panel-title span {
  justify-self: end;
  text-align: right;
  line-height: 1.45;
}

.settings-title {
  grid-template-columns: 40px auto minmax(0, 1fr);
  align-items: center;
}

.icon-back {
  display: grid;
  place-items: center;
  width: 40px;
  min-width: 40px;
  height: 40px;
  min-height: 40px;
  border: 1px solid #eeeeee;
  border-radius: 999px;
  background: #f8f9fa;
  color: #111111;
  padding: 0;
  font-size: 28px;
  font-weight: 400;
  line-height: 1;
}

.chart {
  width: 100%;
  height: 280px;
}

.button-row {
  justify-content: flex-start;
  flex-wrap: wrap;
  gap: 12px;
}

button {
  min-height: 52px;
  border: 1px solid #111111;
  border-radius: 16px;
  background: #ffffff;
  color: #111111;
  padding: 0 20px;
  transition: opacity 250ms ease-out, transform 250ms ease-out;
}

button:hover {
  opacity: 0.82;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.58;
}

button.primary {
  border-color: #111111;
  background: #111111;
  color: #ffffff;
  font-weight: 600;
}

.form {
  display: grid;
  gap: 18px;
}

.form label,
.switch {
  display: grid;
  gap: 8px;
  color: #666666;
  font-size: 14px;
}

.form input,
.rule-row input {
  min-width: 0;
  height: 52px;
  border: 1px solid #eeeeee;
  border-radius: 16px;
  background: #ffffff;
  color: #111111;
  padding: 0 16px;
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

.settings-list {
  display: grid;
  border-top: 1px solid #eeeeee;
}

.settings-list button {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 16px;
  min-height: 72px;
  border: 0;
  border-bottom: 1px solid #eeeeee;
  border-radius: 0;
  background: transparent;
  padding: 16px 0;
  text-align: left;
}

.settings-list span {
  color: #111111;
  font-size: 16px;
  font-weight: 600;
}

.settings-list strong {
  max-width: 170px;
  color: #999999;
  font-size: 14px;
  font-weight: 500;
  overflow-wrap: anywhere;
  text-align: right;
}

.rule-list {
  display: grid;
  gap: 10px;
}

.rule-row {
  border-bottom: 1px solid #eeeeee;
  padding-bottom: 10px;
}

.rule-row input {
  width: 86px;
}

.decision-grid .accent {
  color: #00a15c;
}

.up,
.bad {
  color: #d93a3a;
}

.down,
.ok {
  color: #00a15c;
}

.notice,
.error-text,
.error-banner {
  margin: 0;
  font-size: 13px;
}

.error-text,
.error-banner {
  color: #d93a3a;
}

.error-banner {
  margin-bottom: 24px;
  border: 1px solid rgba(217, 58, 58, 0.2);
  border-radius: 16px;
  background: #ffffff;
  padding: 16px;
}

.toast {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: grid;
  place-items: center;
  background: rgba(17, 17, 17, 0.58);
  animation: toastIn 250ms ease-out forwards;
  pointer-events: none;
}

.toast::before {
  position: absolute;
  width: min(72vw, 320px);
  aspect-ratio: 1.08;
  content: "";
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 34px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 18px 52px rgba(0, 0, 0, 0.12);
}

.toast-gif {
  position: relative;
  z-index: 1;
  width: min(52vw, 230px);
  height: auto;
  border-radius: 24px;
  object-fit: contain;
}

@keyframes toastIn {
  from {
    opacity: 0;
  }

  to {
    opacity: 1;
  }
}

.profile-list {
  display: grid;
  gap: 0;
  border-top: 1px solid #eeeeee;
}

.profile-list p {
  display: grid;
  grid-template-columns: 88px minmax(0, 1fr);
  align-items: center;
  gap: 16px;
  margin: 0;
  padding: 16px 0;
  border-bottom: 1px solid #eeeeee;
}

.profile-list span {
  color: #999999;
  font-size: 14px;
}

.profile-list strong {
  color: #111111;
  font-family: Inter, "PingFang SC", "Helvetica Neue", Arial, sans-serif;
  font-size: 16px;
  font-weight: 600;
  text-align: right;
  overflow-wrap: anywhere;
}

.profile-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 24px;
}

.profile-actions button {
  min-width: 112px;
}

.empty-state {
  display: grid;
  gap: 12px;
}

.empty-state span,
.account-list span,
.account-list small,
.account-list p,
.mail-log-list span,
.mail-log-list small,
.mail-log-list p {
  color: #999999;
  font-size: 14px;
}

.empty-state h2,
.empty-state p {
  margin: 0;
}

.empty-state h2 {
  color: #111111;
  font-size: 24px;
  font-weight: 600;
}

.empty-state p {
  color: #666666;
  line-height: 1.7;
}

.empty-state button {
  justify-self: start;
  margin-top: 8px;
}

.account-list,
.mail-log-list {
  display: grid;
  gap: 0;
  border-top: 1px solid #eeeeee;
}

.account-list article,
.mail-log-list article {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 8px 16px;
  border-bottom: 1px solid #eeeeee;
  padding: 16px 0;
}

.account-list article > div,
.mail-log-list article > div {
  display: grid;
  gap: 4px;
  min-width: 0;
}

.account-list article > div:last-of-type,
.mail-log-list article > div:last-of-type {
  justify-items: end;
  text-align: right;
}

.account-list strong,
.account-list b,
.mail-log-list strong,
.mail-log-list b {
  color: #111111;
  font-size: 16px;
  font-weight: 600;
}

.account-list p,
.mail-log-list p {
  grid-column: 1 / -1;
  margin: 0;
}

.tabs {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 10;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  border-top: 1px solid #eeeeee;
  background: #ffffff;
}

.tabs button {
  display: grid;
  place-items: center;
  gap: 2px;
  min-width: 0;
  min-height: 64px;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: #999999;
  padding: 5px 2px;
  font-size: 11px;
}

.tabs button span {
  font-size: 17px;
  line-height: 1;
}

.tabs button.active {
  color: #111111;
  font-weight: 600;
}

@media (max-width: 420px) {
  .shell {
    padding-right: 16px;
    padding-left: 16px;
  }

  .status-card,
  .futures-strip,
  .metric-grid,
  .futures-detail {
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

@media (max-width: 560px) {
  .topbar {
    align-items: flex-start;
    margin-bottom: 18px;
  }

  .topbar h1 {
    font-size: 28px;
  }

  .icon-button {
    width: 42px;
    height: 42px;
    border-radius: 14px;
  }

  .decision-card,
  .market-card,
  .panel,
  .futures-strip {
    padding: 20px;
  }

  .market-head {
    gap: 12px;
  }

  .market-head strong {
    font-size: 22px;
  }

  .change-pill {
    min-width: 86px;
    padding: 7px 10px;
  }

  .change-pill b {
    font-size: 16px;
  }

  .change-pill small {
    font-size: 13px;
  }

  .panel-title {
    grid-template-columns: 1fr;
  }

  .panel-title span {
    justify-self: start;
    text-align: left;
  }

  .market-grid strong,
  .decision-grid strong {
    font-size: 20px;
  }

  .market-close strong {
    font-size: 42px;
  }

  .futures-head strong {
    font-size: 34px;
  }
}

@media (max-width: 360px) {
  .shell {
    padding-right: 14px;
    padding-left: 14px;
  }

  .topbar h1 {
    font-size: 26px;
  }

  .market-card,
  .decision-card,
  .panel,
  .futures-strip {
    padding: 18px;
  }

  .market-head strong {
    font-size: 20px;
  }

  .change-pill {
    min-width: 78px;
  }

  .market-close strong {
    font-size: 38px;
  }

  .market-grid > div,
  .futures-grid > div,
  .decision-grid > div {
    gap: 10px;
    padding: 14px 0;
  }

  .market-grid span,
  .decision-grid span,
  .market-grid small,
  .decision-grid small {
    font-size: 12px;
  }

  .market-grid strong,
  .decision-grid strong {
    font-size: 18px;
  }
}
</style>
