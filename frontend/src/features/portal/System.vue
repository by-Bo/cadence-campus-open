<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { logs } from '../../platform'
import { BOOK_KEY } from '../../services/campus'
import { getResourceMetrics } from '../../services/schedule'
import { clock, TODAY, NOW } from '../../services/time'
import { buildings, key as operationsKey, read as readOperations } from '../operations/model'
import { assistantFeedback, defaultParameters, dictionaryEntries, portalParameters, saveDictionary, saveParameters, type DictionaryEntry } from './model'

const props = defineProps<{ page:string }>()
const route = useRoute()
const router = useRouter()
const date = ref(typeof route.query.date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(route.query.date) ? route.query.date : TODAY)
const refresh = ref(0)
function refreshMetrics(event: StorageEvent) { if (event.key === BOOK_KEY || event.key === operationsKey || event.key === null) refresh.value++ }
onMounted(() => window.addEventListener('storage', refreshMetrics))
onUnmounted(() => window.removeEventListener('storage', refreshMetrics))
const metrics = computed(() => { void refresh.value; return getResourceMetrics(date.value || TODAY) })
const detail = computed(() => route.query.detail === 'hold' || route.query.detail === 'used' ? route.query.detail : '')
const relevantRows = computed(() => {
  return metrics.value.rows.filter(row => detail.value === 'used' ? row.status === 'completed' && row.checkedAt !== undefined : ['pending','confirmed','in_use'].includes(row.status))
})
const building = ref('')
const repairRows = computed(() => {
  void refresh.value
  return readOperations().repairs.filter(row =>
    (!building.value || row.building === building.value) && row.history[0]?.at.slice(0, 10) === date.value,
  )
})
const questionRows = computed(() => assistantFeedback.value.filter(row => row.at.slice(0, 10) === date.value))
const hotspots = computed(() => {
  const counts = new Map<string, number>()
  for (const row of repairRows.value.filter(row => row.status !== '已取消')) {
    const label = row.building + ' · ' + row.category
    counts.set(label, (counts.get(label) ?? 0) + 1)
  }
  return [...counts].sort((a, b) => b[1] - a[1])
})
const hotspot = ref('')
const displayedRepairs = computed(() => repairRows.value.filter(row =>
  !hotspot.value || (row.status !== '已取消' && hotspot.value === row.building + ' · ' + row.category),
))
watch([date, building], () => { hotspot.value = '' })
const statuses = {
  pending: '待审核', confirmed: '已确认', in_use: '使用中', completed: '已完成',
  rejected: '已驳回', cancelled: '已取消', no_show: '未到场', expired: '已超时',
}
function changeDate() {
  if (date.value) void router.replace({ query: { date: date.value, detail: detail.value || undefined } })
}
const parameterFields = [
  { key: 'reviewTTLMinutes', label: '预约审核时限（分钟）', max: 10080 },
  { key: 'checkinGraceMinutes', label: '核销宽限（分钟）', max: 1440 },
  { key: 'repairAutoConfirmDays', label: '报修自动确认（天）', max: 365 },
  { key: 'repairRepeatThreshold', label: '重复报修提醒次数', max: 100 },
  { key: 'repairWindowDays', label: '重复报修统计窗口（天）', max: 365 },
] as const
const params = ref({ ...portalParameters.value })
const feedback = ref('')
watch(portalParameters, value => { params.value = { ...value } })
function persist() {
  if (!parameterFields.every(({key,max}) => Number.isInteger(params.value[key]) && params.value[key] >= 1 && params.value[key] <= max)) {
    feedback.value = '请核对参数范围。'
    return
  }
  saveParameters(params.value)
  feedback.value = '参数已保存。'
}
const keyword = ref('')
const displayedLogs = computed(() => logs.value.filter(item => [item.actor, item.action, item.detail].some(text => text.includes(keyword.value.trim()))))
const entry = ref<DictionaryEntry>()
function edit(item?: DictionaryEntry) { entry.value = item ? { ...item } : { id: crypto.randomUUID(), category: '', code: '', name: '', enabled: true }; feedback.value = '' }
function persistDictionary() {
  if (!entry.value || ![entry.value.category, entry.value.code, entry.value.name].every(text => text.trim())) return
  if (!saveDictionary(entry.value)) { feedback.value = '同一类别下已存在此编码。'; return }
  entry.value = undefined
  feedback.value = '字典条目已保存。'
}
</script>

<template>
<section v-if="props.page==='A36'">
  <header class="portal-heading"><h1>资源统计</h1><p>开放场地 · 演示统计时点 {{ TODAY }} {{ clock(NOW) }}</p></header>
  <div class="portal-panel portal-actions">
    <label>统计日期<input v-model="date" type="date" @change="changeDate"></label>
    <button @click="refresh++">刷新统计</button>
  </div>
  <div class="portal-grid">
    <article v-for="metric in [
      { id:'hold', label:'预约占用率', numerator:metrics.holdMinutes, denominator:metrics.openMinutes, method:'预约占用分钟 ÷ 全日可预约分钟' },
      { id:'used', label:'核销使用率', numerator:metrics.usedMinutes, denominator:metrics.elapsedOpenMinutes, method:'已核销完成的预约分钟 ÷ 截至统计时点的可预约分钟' },
    ]" :key="metric.id" class="portal-panel">
      <h2>{{ metric.label }}</h2>
      <p class="portal-stat">{{ metric.denominator ? (100 * metric.numerator / metric.denominator).toFixed(1) + '%' : '暂无数据' }}</p>
      <meter v-if="metric.denominator" :aria-label="metric.label" :value="Math.min(metric.numerator,metric.denominator)" :max="metric.denominator"></meter>
      <p>{{ metric.method }}</p>
      <p>{{ metric.numerator }} 分钟 / {{ metric.denominator }} 分钟<span v-if="!metric.denominator"> · 此范围内可预约分钟为零</span></p>
      <RouterLink :to="{query:{date, detail:metric.id}}">查看{{ metric.label }}明细</RouterLink>
    </article>
  </div>
  <section v-if="detail" class="portal-panel">
    <h2>{{ detail==='used' ? '核销使用明细' : '预约占用明细' }}</h2><p>{{ date }} · {{ relevantRows.length }} 条记录</p>
    <p v-if="!relevantRows.length">此日期暂无符合统计口径的记录。</p>
    <ul class="portal-list"><li v-for="row in relevantRows" :key="row.id"><strong>{{ row.id }} · {{ row.roomId }}</strong><p>{{ clock(row.start) }}–{{ clock(row.start+row.duration) }} · {{ row.duration }} 分钟 · {{ statuses[row.status] }}</p></li></ul>
  </section>
  <div class="portal-grid">
    <section class="portal-panel">
      <h2>报修与集中区域</h2>
      <label>报修楼栋<select v-model="building"><option value="">全校</option><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
      <p>{{ date }} · {{ repairRows.length }} 条报修 · 按提交日期</p>
      <details v-if="repairRows.length">
        <summary>查看报修明细</summary>
        <div class="portal-actions" v-if="hotspots.length">
          <button @click="hotspot=''" :aria-pressed="!hotspot">全部</button>
          <button v-for="[label, count] in hotspots" :key="label" :aria-pressed="hotspot===label" @click="hotspot=label">{{ label }} · {{ count }} 条</button>
        </div>
        <ul class="portal-list"><li v-for="item in displayedRepairs" :key="item.id"><strong>{{ item.id }} · {{ item.building }}</strong><p>{{ item.category }} · {{ item.status }}</p></li></ul>
      </details>
    </section>
    <section class="portal-panel">
      <h2>助手反馈</h2>
      <p>{{ date }} · {{ questionRows.length }} 条反馈 · {{ questionRows.filter(item => !item.resolved).length }} 条未解决</p>
      <details v-if="questionRows.length">
        <summary>查看当日反馈</summary>
        <ul class="portal-list"><li v-for="item in questionRows" :key="item.id"><p class="portal-body">{{ item.question }}</p><p>{{ item.resolved ? '已处理' : '待处理' }}</p></li></ul>
      </details>
      <RouterLink to="/p/A35">管理知识与反馈</RouterLink>
    </section>
  </div>
</section>
<section v-else-if="props.page==='A37'">
  <header class="portal-heading"><h1>系统参数</h1></header>
  <div class="portal-panel">
    <form class="portal-editor" @submit.prevent="persist">
      <div class="portal-fields"><label v-for="field in parameterFields" :key="field.key">{{ field.label }}<input v-model.number="params[field.key]" type="number" min="1" :max="field.max" required></label></div>
      <label class="portal-check"><input v-model="params.assistantQueryFailure" type="checkbox">模拟助手场地查询故障</label>
      <div class="portal-actions"><button class="primary">保存参数</button><button type="button" @click="params={...defaultParameters};feedback='已填写默认值，可保存应用。'">填写默认值</button></div>
    </form>
    <p v-if="feedback" role="status">{{ feedback }}</p>
  </div>
</section>
<section v-else-if="props.page==='A38'">
  <header class="portal-heading"><h1>数据字典</h1></header>
  <div class="portal-panel">
    <button @click="edit()">新增条目</button>
    <form v-if="entry" class="portal-editor" @submit.prevent="persistDictionary">
      <div class="portal-fields"><label>类别<input v-model.trim="entry.category" required></label><label>编码<input v-model.trim="entry.code" required></label><label>名称<input v-model.trim="entry.name" required></label></div>
      <label class="portal-check"><input v-model="entry.enabled" type="checkbox">启用</label>
      <div class="portal-actions"><button class="primary">保存条目</button><button type="button" @click="entry=undefined">取消</button></div>
    </form>
    <p v-if="feedback" role="status">{{ feedback }}</p>
    <ul class="portal-list"><li v-for="item in dictionaryEntries" :key="item.id"><strong>{{ item.name }}</strong><p>{{ item.category }} · {{ item.code }} · {{ item.enabled ? '启用' : '停用' }}</p><button @click="edit(item)">编辑 {{ item.name }}</button></li></ul>
  </div>
</section>
<section v-else>
  <header class="portal-heading"><h1>操作日志</h1></header>
  <div class="portal-panel">
    <label>搜索日志<input v-model="keyword" type="search" placeholder="操作人、动作或内容"></label>
    <p v-if="!displayedLogs.length">暂无符合条件的操作日志。</p>
    <ul class="portal-list"><li v-for="item in displayedLogs" :key="item.id"><strong>{{ item.action }}</strong><p>{{ item.detail }}</p><p>{{ item.actor }} · {{ new Date(item.at).toLocaleString('zh-CN') }}</p></li></ul>
  </div>
</section>
</template>
