<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { analyticsApi, type DrilldownRow, type MetricCard } from '../analyticsApi'
import { errorText, isoDay, useLoader } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const range = ref({ from: isoDay(-6), through: isoDay(0), spaceId: '' })
const appliedRange = ref({ ...range.value })
const rangeError = ref('')
const changesPending = computed(() => (
  range.value.from !== appliedRange.value.from ||
  range.value.through !== appliedRange.value.through ||
  range.value.spaceId.trim() !== appliedRange.value.spaceId
))
const statisticsQuery = computed(() => ({
  ...appliedRange.value,
  spaceId: appliedRange.value.spaceId || undefined,
}))
const state = useLoader(() => analyticsApi.overview(statisticsQuery.value))
const alertsState = useLoader(() => analyticsApi.alerts(statisticsQuery.value))
const loading = computed(() => state.loading.value || alertsState.loading.value)

const metrics = computed(() => state.data.value?.metrics ?? [])
const alerts = computed(() => alertsState.data.value?.alerts ?? [])
const isRatio = (metric:MetricCard) => metric.unit==='RATIO' && metric.code!=='REPAIR_AVG_HOURS'
const ratioMetrics = computed(()=>metrics.value.filter(isRatio))
const calculated = computed(()=>metrics.value.filter(m=>m.state!=='NO_DATA'&&m.value!==null).length)
const noData = computed(()=>metrics.value.length-calculated.value)


const drill = ref<{ metric: MetricCard; rows: DrilldownRow[]; total: number; page: number; error: string; loading: boolean } | null>(null)

let drillRequestId = 0

function closeDrill() {
  drillRequestId++
  drill.value = null
}

async function reloadStatistics() {
  if (loading.value) return
  closeDrill()
  await Promise.all([state.reload(), alertsState.reload()])
}

function applyFilters() {
  if (loading.value) return
  rangeError.value = ''
  const { from, through, spaceId } = range.value
  if (!from || !through || from > through) {
    rangeError.value = '请选择有效的统计日期，开始日期须早于或等于结束日期。'
    return
  }
  appliedRange.value = { from, through, spaceId: spaceId.trim() }
  void reloadStatistics()
}

onUnmounted(() => { drillRequestId++ })

const metricText = (metric: MetricCard) => {
  if (metric.state === 'NO_DATA' || metric.value === null) return '暂无数据'
  const num = typeof metric.value === 'string' ? Number(metric.value) : metric.value
  if (metric.code === 'REPAIR_AVG_HOURS') return `${num.toFixed(1)} 小时`
  if (isRatio(metric)) return `${(num * 100).toFixed(1)}%`
  if (metric.unit === 'MINUTES') return `${Math.round(num)} 分钟`
  if (metric.unit === 'HOURS') return `${num.toFixed(1)} 小时`
  return `${num}`
}

const ratioCaption = (metric: MetricCard) => {
  if (!isRatio(metric)) return '绝对指标 · 直接统计'
  if (metric.state === 'NO_DATA') return `分母为 0（${metric.denominator}），按规范不展示 0%`
  return `${metric.numerator} / ${metric.denominator}`
}

const meterWidth = (metric: MetricCard) => {
  if (metric.state === 'NO_DATA' || metric.value === null || !isRatio(metric)) return 0
  const num = typeof metric.value === 'string' ? Number(metric.value) : metric.value
  return Math.min(100, Math.max(0, num * 100))
}

const openDrill = async (metric: MetricCard, page = 1) => {
  if (loading.value) return
  const requestId = ++drillRequestId
  drill.value = { metric, rows: [], total: 0, page, error: '', loading: true }
  try {
    const result = await analyticsApi.drilldown({
      metricCode: metric.code,
      ...statisticsQuery.value,
      page,
      size: 12,
    })
    if (requestId !== drillRequestId) return
    drill.value = { metric, rows: result.items, total: result.total, page, error: '', loading: false }
  } catch (e) {
    if (requestId === drillRequestId && drill.value) drill.value = { ...drill.value, rows: [], total: 0, error: errorText(e), loading: false }
  }
}

const levelText: Record<string, string> = { HIGH: '高', MEDIUM: '中', LOW: '低' }
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>运营 · 业务统计</p>
      <h1>业务统计</h1>
      <p>预约占用、核销、维修完成、反馈闭环与问答未解决率，指标均按同一时间窗与空间范围计算，支持下钻到事实行。</p>
    </div>
  </header>

  <section class="sc-card">
    <header>
      <h2>统计条件</h2>
      <form class="sc-actions" @submit.prevent="applyFilters">
        <label class="sc-field"><span>开始日期</span><input v-model="range.from" type="date" :disabled="loading" required></label>
        <label class="sc-field"><span>结束日期</span><input v-model="range.through" type="date" :disabled="loading" required></label>
        <label class="sc-field"><span>空间过滤（选填）</span><input v-model="range.spaceId" :disabled="loading" placeholder="如 T3-101"></label>
        <button class="primary" type="submit" :disabled="loading">{{ loading ? '正在统计…' : '重新统计' }}</button>
      </form>
    </header>
    <p v-if="rangeError" class="sc-error" role="alert">{{ rangeError }}</p>
    <p v-else-if="changesPending" class="sc-note" role="status">筛选条件尚未应用，当前图表与明细仍使用已提交的条件。</p>
    <p v-else class="sc-note">默认统计最近 7 天。分母为 0 时显示「暂无数据」。</p>
  </section>

  <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="reloadStatistics" :disabled="loading">重试</button></div>
  <div class="sc-loading" v-else-if="loading">正在汇总统计指标…</div>
  <template v-else-if="state.data.value">
    <div class="analysis-visual">
      <section class="sc-card analysis-rates">
        <header><div><h2>核心业务效率对比</h2><p class="sc-note">同一统计窗口 · 点击指标查看事实行</p></div><span class="sc-chip info">真实统计</span></header>
        <button v-for="metric in ratioMetrics" :key="metric.code" type="button" class="analysis-rate" @click="openDrill(metric)">
          <span>{{metric.name}}</span><span class="analysis-bar" :class="{'no-data':metric.state==='NO_DATA'}"><i v-if="metric.state!=='NO_DATA'&&metric.value!==null" :style="{width:meterWidth(metric)+'%'}"/></span>
          <strong>{{metricText(metric)}}</strong>
        </button>
        <div class="analysis-axis"><span>0%</span><span>25%</span><span>50%</span><span>75%</span><span>100%</span></div>
      </section>
      <section class="sc-card analysis-coverage">
        <header><div><h2>统计覆盖情况</h2><p class="sc-note">数据可用性一览</p></div></header>
        <div class="analysis-ring" :style="{'--coverage':(metrics.length?calculated/metrics.length*100:0)+'%'}"><div><b>{{calculated}}<small> / {{metrics.length}}</small></b><span>有效统计项</span></div></div>
        <dl><div><dt>已统计</dt><dd>{{calculated}}</dd></div><div><dt>无有效样本</dt><dd>{{noData}}</dd></div><div><dt>统计窗口</dt><dd>{{state.data.value.days}} 天</dd></div></dl>
        <p class="sc-note">无有效分母的比率不参与计算，不按 0% 处理。</p>
      </section>
    </div>
    <div class="sc-grid">
      <article class="sc-metric" v-for="metric in metrics" :key="metric.code">
        <header>
          <h3>{{ metric.name }}</h3>
          <span class="sc-chip" :class="metric.state === 'NO_DATA' ? 'neutral' : 'ok'">{{ metric.state === 'NO_DATA' ? '无数据' : '已统计' }}</span>
        </header>
        <b>{{ metricText(metric) }}</b>
        <small>{{ ratioCaption(metric) }}</small>
        <div class="sc-meter" v-if="isRatio(metric)"><i :style="{ width: meterWidth(metric) + '%' }"></i></div>
        <div class="sc-actions">
          <button class="text-btn" type="button" @click="openDrill(metric)">下钻明细</button>
        </div>
      </article>
    </div>
    <p class="sc-note">统计窗口 {{ state.data.value.from }} ~ {{ state.data.value.through }} · {{ state.data.value.days }} 天 · {{ state.data.value.spaceId || '全部空间' }}</p>
  </template>

  <section class="sc-card" v-if="drill">
    <header>
      <h2>{{ drill.metric.name }} · 明细</h2>
      <div class="sc-actions">
        <span class="sc-note" v-if="!drill.loading && !drill.error">共 {{ drill.total }} 行</span>
        <button class="text-btn" type="button" @click="closeDrill">收起</button>
      </div>
    </header>
    <div class="sc-error" v-if="drill.error"><span>{{ drill.error }}</span></div>
    <div class="sc-loading" v-else-if="drill.loading">读取明细…</div>
    <div class="sc-empty" v-else-if="!drill.rows.length">该指标在当前条件下没有事实行。</div>
    <div class="analysis-table-scroll" v-else tabindex="0" aria-label="统计明细表格">
    <table class="sc-table">
      <thead><tr><th>空间</th><th>日期</th><th>维度</th><th>状态</th><th>时长</th><th>说明</th></tr></thead>
      <tbody>
        <tr v-for="row in drill.rows" :key="row.id">
          <td>{{ row.spaceName || row.spaceId || '—' }}</td>
          <td>{{ row.bizDate || '—' }}</td>
          <td>{{ row.dimension || '—' }}</td>
          <td>{{ row.status || '—' }}</td>
          <td>{{ row.minutes ?? '—' }}</td>
          <td>{{ row.detail || '—' }}</td>
        </tr>
      </tbody>
    </table>
    </div>
    <div class="sc-pager" v-if="drill.total > 12">
      <span>第 {{ drill.page }} / {{ Math.ceil(drill.total / 12) }} 页</span>
      <div class="sc-actions">
        <button class="secondary" type="button" :disabled="drill.page <= 1" @click="openDrill(drill.metric, drill.page - 1)">上一页</button>
        <button class="secondary" type="button" :disabled="drill.page * 12 >= drill.total" @click="openDrill(drill.metric, drill.page + 1)">下一页</button>
      </div>
    </div>
  </section>

  <section class="sc-card">
    <header><h2>预警与关注</h2><span class="sc-note">同窗口的故障聚集与积压提醒</span></header>
    <div class="sc-error" v-if="alertsState.error.value"><span>{{ alertsState.error.value }}</span><button class="secondary" type="button" @click="alertsState.reload()" :disabled="loading">重试</button></div>
    <div class="sc-loading" v-else-if="alertsState.loading.value">正在检查预警…</div>
    <div class="sc-empty" v-else-if="!alerts.length">当前窗口没有触发预警，运行状态平稳。</div>
    <template v-if="!alertsState.loading.value && !alertsState.error.value">
    <div class="sc-alert" v-for="alert in alerts" :key="alert.code + (alert.spaceId || '') + alert.windowFrom" :class="{ high: alert.level === 'HIGH' }">
      <div class="sc-alert-head">
        <b>{{ alert.spaceName || alert.spaceId || '全校' }} · {{ alert.categoryCode || alert.code }}</b>
        <span class="sc-chip" :class="alert.level === 'HIGH' ? 'risk' : 'warn'">{{ levelText[alert.level] || alert.level }}风险</span>
      </div>
      <p>{{ alert.message }}</p>
      <small class="sc-note">统计区间 {{ alert.windowFrom }} ~ {{ alert.windowTo }}</small>
    </div>
    </template>
  </section>
</template>

<style scoped>
.analysis-table-scroll { overflow-x: auto; }
.analysis-table-scroll .sc-table { min-width: 540px; }
.analysis-visual{display:grid;grid-template-columns:minmax(0,1.8fr) minmax(225px,1fr);gap:16px}
.analysis-visual .sc-card{margin:0;min-width:0;background:#fff}
.analysis-visual h2{color:#1c3c5d;font-size:16px;margin:0 0 4px}.analysis-visual header p{margin:0}
.analysis-rate{display:grid;grid-template-columns:110px minmax(0,1fr) 89px;align-items:center;gap:11px;width:100%;padding:12px 0;border:0;border-bottom:1px solid #e5edf4;background:transparent;color:#29476b;font:inherit;font-size:12px;text-align:left;cursor:pointer;min-height:44px}
.analysis-rate:hover{background:#f2f7fd}.analysis-rate:focus-visible{outline:2px solid #548dcc;outline-offset:2px}.analysis-rate strong{text-align:right;font-size:13px;font-variant-numeric:tabular-nums}.analysis-bar{display:block;height:10px;background:#e6edf5;border-radius:3px;overflow:hidden}.analysis-bar i{display:block;height:100%;background:linear-gradient(90deg,#2b69b2,#55a6e1);border-radius:3px}.analysis-bar.no-data{background:repeating-linear-gradient(135deg,#edf1f6 0,#edf1f6 4px,#e0e7ef 4px,#e0e7ef 7px)}.analysis-axis{display:flex;justify-content:space-between;font-size:10px;color:#647f9c;margin:9px 100px 0 121px}
.analysis-coverage{display:grid;align-content:start;gap:12px}.analysis-coverage>header{margin-bottom:0}.analysis-ring{margin:0 auto;width:132px;height:132px;padding:12px;border-radius:50%;background:conic-gradient(#2d76bd var(--coverage),#dbe5f0 0)}
.analysis-ring>div{width:100%;height:100%;display:grid;place-content:center;gap:3px;text-align:center;border-radius:50%;background:white;color:#26466c}.analysis-ring b{font-size:29px;font-variant-numeric:tabular-nums}.analysis-ring b small{font-size:13px;color:#6e839c}.analysis-ring span{font-size:11px;color:#5c7691}.analysis-coverage dl{display:grid;gap:7px}.analysis-coverage dl>div{display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #e6edf3;padding:6px 0;font-size:12px;color:#536e8a}.analysis-coverage dd{margin:0;font-weight:650;color:#173b64}
@media(max-width:850px){.analysis-visual{grid-template-columns:1fr}.analysis-rate{grid-template-columns:90px minmax(0,1fr) 74px;gap:8px}.analysis-axis{margin-left:98px;margin-right:82px}}
</style>
