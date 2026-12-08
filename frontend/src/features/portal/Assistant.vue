<script setup lang="ts">
import { ArrowUpRight, Bot, BookOpen, CalendarDays, Clock, MessageCircle, Plus, Send, Settings2 } from 'lucide-vue-next'
import RoomTag from '../../components/RoomTag.vue'
import { computed, nextTick, ref, watch } from 'vue'
import { identity } from '../../platform'
import { campus, rooms } from '../../services/campus'
import { buildingLabel, findBuilding, roomBuilding } from '../../services/roomInventory'
import { clock, dayLabel, isDate, LAST_DAY, NOW, TODAY } from '../../services/time'
import { parseBookingTurn } from './bookingLanguage'
import type { Availability } from '../../services/types'
import { store as academic, timeMinutes } from '../academic/academic'
import { portalParameters, reportQuestion, reservationSource, sourceLink } from './model'

interface Conditions { people: number | null; date: string; start: string; duration: number | null; projector: boolean; area?: string }
interface Session { turns: string[]; conditions: Conditions; reservation: boolean }
const empty = (): Session => ({ turns: [], conditions: { people: null, date: TODAY, start: '', duration: null, projector: false }, reservation: false })
const key = () => 'cadence.portal.assistant.' + identity.value.id
function restore(): Session { return JSON.parse(sessionStorage.getItem(key()) ?? 'null') ?? empty() }
const state = ref(restore())
const question = ref('')
const thread = ref<HTMLElement>()
const manual = ref<keyof Conditions | 'all'>()
const conditionLabels: Record<keyof Conditions, string> = {
  date: '日期', start: '开始时间', duration: '时长', people: '人数', projector: '设备', area: '楼栋',
}
const conditionValues = computed<Record<keyof Conditions, string>>(() => {
  if (!state.value.reservation && !fallback.value) return {
    date: '待确认', start: '待确认', duration: '待确认', people: '待确认', projector: '待确认', area: '不限楼栋',
  }
  const { people, date, start, duration, projector, area } = state.value.conditions
  const dateText = date === TODAY ? '今天' : dayLabel(date, { month: 'long', day: 'numeric' })
  return {
    date: dateText, start: start || '待补充', duration: duration ? duration + ' 分钟' : '待补充',
    people: people ? people + ' 人' : '待补充', projector: projector ? '需要投影' : '无设备要求', area: area ? buildingLabel(area) : '不限楼栋',
  }
})
function editCondition(key: keyof Conditions) {
  state.value.reservation = true
  manual.value = key
  void nextTick(() => document.getElementById('assistant-' + key)?.focus())
}
const fallback = ref(false)
const message = ref('')
const reported = ref(false)
const busy = ref(false)
const available = ref<Availability[]>([])
const previewRooms = ref<Availability[]>()
const previewFailure = ref(false)
let previewRequest = 0
async function loadPreview() {
  const id = ++previewRequest
  previewRooms.value = undefined
  previewFailure.value = false
  try {
    const candidates = rooms.filter(room => room.enabled !== false && room.capacity >= 8 && room.equipment.includes('投影'))
    const rows = await campus.getRoomAvailabilities(candidates.map(room => room.id), TODAY)
    if (id === previewRequest) previewRooms.value = rows.filter(row => row.segments.some(seg => seg.kind === 'free' && seg.start <= NOW && seg.end >= NOW + 60))
  } catch {
    if (id === previewRequest) previewFailure.value = true
  }
}
watch(() => state.value.turns.length, length => { if (!length) void loadPreview() }, { immediate: true })
const areas = computed(() => [...new Set(rooms.map(roomBuilding))])
const visibleCount = ref(6)
const segmentLabels = { free: '空闲', teaching: '教学', reserved: '占用', pending: '待审核', closed: '停用' }

const checkedAt = ref('')
const nextCondition = computed(() => {
  const data = state.value.conditions
  if (!data.duration) return '需要连续使用多久？'
  if (!data.people) return '有多少人参加？'
  if (!data.start) return '希望几点开始？'
  return ''
})
const startMinute = computed(() => {
  const [hour, minute] = state.value.conditions.start.split(':').map(Number)
  return hour * 60 + minute
})
const understood = computed(() => {
  const { date, people, start, duration, projector, area } = state.value.conditions
  const details = [conditionValues.value.date]
  if (start && Number.isFinite(startMinute.value)) {
    const end = startMinute.value + Number(duration)
    details.push(duration && end <= 1440 ? start + '–' + clock(end) : start + ' 开始')
  }
  if (people) details.push(people + ' 人')
  if (projector) details.push('需要投影')
  if (area) details.push(buildingLabel(area))
  return isDate(date) ? '我读到的预约条件是 ' + details.join('，') + '。' : '请确认预约日期。'
})
let request = 0
function invalidate() {
  request++
  available.value = []
  visibleCount.value = 6
  checkedAt.value = ''
  busy.value = false
  message.value = ''
}
watch(() => state.value.turns.length, () => {
  if (thread.value) thread.value.scrollTop = thread.value.scrollHeight
}, { flush: 'post' })
watch(state, value => sessionStorage.setItem(key(), JSON.stringify(value)), { deep: true, flush: 'sync' })
watch(() => state.value.conditions, invalidate, { deep: true, flush: 'sync' })
watch(() => portalParameters.value.assistantQueryFailure, invalidate)
watch(() => identity.value.id, () => {
  state.value = restore()
  question.value = ''
  reported.value = false
  fallback.value = false
  manual.value = undefined
  invalidate()
})
function reset() { state.value = empty(); question.value = ''; fallback.value = false; manual.value = undefined; reported.value = false }
function applyTurn(turn: string, parsed: ReturnType<typeof parseBookingTurn>) {
  const data = state.value.conditions
  data.people = parsed.people ?? data.people
  data.projector = parsed.projector ?? data.projector
  data.start = parsed.start ?? data.start
  data.date = parsed.date ?? data.date
  data.duration = parsed.duration ?? data.duration
  if (/(?:两|二|2)节课/.test(turn) && parsed.duration === undefined) {
    const periods = academic.value.term.periods.filter(period => turn.includes('下午') ? period.start >= '12:00' : turn.includes('上午') ? period.start < '12:00' : true)
    const lengths = [...new Set(periods.map(period => timeMinutes(period.end) - timeMinutes(period.start)))]
    data.duration = lengths.length === 1 ? lengths[0]! : null
  }
  const region = findBuilding(turn.normalize('NFKC'), areas.value)
  if (region) data.area = region
}
function send(prefill?: string) {
  const turn = (prefill ?? question.value).trim()
  if (!turn) return
  question.value = ''
  state.value.turns.push(turn)
  reported.value = false
  const parsed = parseBookingTurn(turn)
  state.value.reservation = state.value.reservation || /场地|预约|教室|投影|审批|[34三四]\s*教/.test(turn) ||
    (parsed.start !== undefined && parsed.duration !== undefined && parsed.people !== undefined)
  if (!state.value.reservation) return
  applyTurn(turn, parsed)
  if (!nextCondition.value && !fallback.value) void lookup()
}
async function lookup() {
  invalidate()
  state.value.reservation = true
  const { people, date, duration, projector, area } = state.value.conditions
  const start = startMinute.value
  if (nextCondition.value) { message.value = nextCondition.value; return }
  if (!people || !duration || !Number.isInteger(people) || people < 1 || !Number.isInteger(duration) || duration < 5 || start % 5 || duration % 5 || !isDate(date) || date < TODAY || date > LAST_DAY || start < 0 || start + duration > 1440 || (date === TODAY && start < NOW)) {
    message.value = '请核对人数、预约日期、起点和时长。起点与时长按 5 分钟填写。'
    manual.value = 'all'
    return
  }
  busy.value = true
  const id = request
  try {
    if (portalParameters.value.assistantQueryFailure) throw new Error('受控查询故障')
    const possible = rooms.filter(room => room.enabled !== false && room.capacity >= people && (!projector || room.equipment.includes('投影')) && (!area || roomBuilding(room) === area))
    const results = await campus.getRoomAvailabilities(possible.map(room => room.id), date)
    if (id !== request) return
    available.value = results.filter(row => row.segments.some(seg => seg.kind === 'free' && seg.start <= start && seg.end >= start + duration))
    checkedAt.value = new Date().toLocaleString('zh-CN')
    if (!available.value.length) message.value = '当前条件下没有可用场地。可以调整起点、时长、人数或设备要求。'
  } catch {
    if (id === request) message.value = '场地查询暂不可用，条件已保留。请重试查询。'
  } finally {
    if (id === request) busy.value = false
  }
}
function reservationLink(item: Availability) {
  const { date, duration, people, projector } = state.value.conditions
  return { path: '/reservation', query: { room: item.room.id, date, start: startMinute.value, duration, people, projector: Number(projector) } }
}
function report() { reportQuestion(state.value.turns.join('\n'), reservationSource.value?.id); reported.value = true }
function simulate() { fallback.value = !fallback.value; invalidate(); if (fallback.value) manual.value = 'all' }
</script>

<template>
<section class="assistant-page">
  <header class="portal-heading assistant-heading">
    <div><div class="kicker"><span class="accent-line"></span>校园智能服务 <span class="english-kicker">ASSISTANT</span></div><h1>智能助手</h1><p>用自然语言寻找合适的教室，核对预约条件与规则。</p></div>
    <details class="assistant-demo-control">
      <summary><Settings2 :size="16" aria-hidden="true"/>演示控制</summary>
      <button type="button" @click="simulate">{{ fallback ? '恢复对话演示' : '模拟模型超时' }}</button>
    </details>
  </header>
  <div class="assistant-workspace">
  <div class="portal-panel assistant-dialogue">
    <div class="assistant-panel-head">
      <h2><MessageCircle :size="19" aria-hidden="true"/>对话</h2>
      <div class="portal-actions">
        <button type="button" @click="reset"><Plus :size="15" aria-hidden="true"/>新对话</button>
      </div>
    </div>
    <div ref="thread" class="assistant-thread">
    <p v-if="fallback" role="status">模型响应超时。已切换到标准问答和手动筛选。</p>
    <ul v-if="state.turns.length" class="portal-list" aria-label="当前对话">
      <li v-for="(turn, index) in state.turns" :key="index"><span>你</span><p>{{ turn }}</p></li>
    </ul>
    <div v-else-if="!fallback" class="assistant-start">
      <span class="assistant-symbol"><Bot :size="28" aria-hidden="true"/></span>
      <strong>想找什么样的教室？</strong>
      <p>告诉我日期、使用人数、时长或者设备需求。</p>
      <div class="assistant-prompts">
        <button type="button" @click="send('明天下午四点，8 个人，要投影，用一个半小时的教室')"><CalendarDays :size="20" aria-hidden="true"/><span><b>明天下午预约教室</b><small>16:00 开始 · 8 人 · 90 分钟 · 需要投影</small></span><ArrowUpRight :size="16" aria-hidden="true"/></button>
        <button type="button" @click="send('今天下午四点，8个人，找4教有投影的教室用2小时')"><Clock :size="20" aria-hidden="true"/><span><b>找今天的空闲空间</b><small>4 教 · 16:00 开始 · 8 人 · 2 小时</small></span><ArrowUpRight :size="16" aria-hidden="true"/></button>
        <RouterLink v-if="reservationSource" :to="sourceLink(reservationSource)"><BookOpen :size="20" aria-hidden="true"/><span><b>预约需要审核吗？</b><small>查阅当前发布的预约指南</small></span><ArrowUpRight :size="16" aria-hidden="true"/></RouterLink>
      </div>
    </div>
    <div v-if="state.reservation && state.turns.length && !fallback" class="assistant-reply" aria-live="polite">
      <Bot :size="20" aria-hidden="true"/>
      <div><strong>节律助手</strong><p>{{ understood }}</p><p v-if="nextCondition">{{ nextCondition }}</p></div>
    </div>
    </div>
    <form v-if="!fallback" class="portal-actions assistant-compose" @submit.prevent="send()">
      <label class="portal-grow"><span class="sr-only">咨询内容</span><input v-model="question" maxlength="200" placeholder="例如 16:00 开始，连续 2 小时"></label>
      <button type="submit" class="primary" aria-label="发送" :disabled="!question.trim()"><Send :size="20" aria-hidden="true"/></button>
    </form>
    <div class="assistant-tools">
      <p v-if="state.turns.length && !state.reservation">当前知识库没有与此问题匹配的条款。可联系校园服务台转介，也可提交问题。</p>
      <button v-if="state.turns.length" type="button" :disabled="reported" @click="report">{{ reported ? '已提交反馈' : '反馈此问题' }}</button>
    </div>
  </div>
  <div class="portal-panel assistant-results">
    <div class="assistant-panel-head"><h2><CalendarDays :size="19" aria-hidden="true"/>空间顾问</h2></div>
    <div class="assistant-intent">
      <div class="assistant-intent-head"><span><Bot :size="18" aria-hidden="true"/>预约条件</span><small>{{ state.reservation || fallback ? '已录入 · 可编辑' : '等待咨询' }}</small></div>
      <div class="assistant-conditions" aria-label="预约条件">
      <button v-for="(label, key) in conditionLabels" :key="key" type="button" :aria-label="'修改' + label + '，当前' + conditionValues[key]" :aria-pressed="manual === key" @click="editCondition(key)">
        <small>{{ label }}</small><strong>{{ conditionValues[key] }}</strong>
      </button>
      </div>
    </div>
    <template v-if="state.reservation || fallback">
    <div class="portal-actions">
      <button type="button" @click="manual = manual ? undefined : 'all'">{{ manual ? '收起筛选条件' : '编辑全部条件' }}</button>
      <button type="button" class="primary" :disabled="busy || !!nextCondition" @click="lookup">{{ busy ? '查询中…' : '查询场地' }}</button>
    </div>
    <form v-if="manual" class="portal-fields assistant-fields" @submit.prevent="lookup">
      <label v-show="manual === 'all' || manual === 'date'">日期<input id="assistant-date" v-model="state.conditions.date" type="date" :min="TODAY" :max="LAST_DAY"></label>
      <label v-show="manual === 'all' || manual === 'start'">开始时间<input id="assistant-start" v-model="state.conditions.start" type="time" step="300"></label>
      <label v-show="manual === 'all' || manual === 'duration'">时长（分钟）<input id="assistant-duration" v-model.number="state.conditions.duration" type="number" min="5" step="5"></label>
      <label v-show="manual === 'all' || manual === 'people'">人数<input id="assistant-people" v-model.number="state.conditions.people" type="number" min="1"></label>
      <label v-show="manual === 'all' || manual === 'area'">楼栋<select id="assistant-area" v-model="state.conditions.area"><option value="">不限楼栋</option><option v-for="area in areas" :key="area" :value="area">{{ buildingLabel(area) }}</option></select></label>
      <label v-show="manual === 'all' || manual === 'projector'" class="portal-check"><input id="assistant-projector" v-model="state.conditions.projector" type="checkbox">需要投影</label>
    </form>
    <p v-if="message" role="status">{{ message }}</p>
    <details v-if="reservationSource" class="assistant-source">
      <summary><BookOpen :size="15" aria-hidden="true"/>预约规则</summary>
      <p>{{ reservationSource.body.split('\n')[1] }}</p>
      <p>{{ reservationSource.department }} · v{{ reservationSource.version }} · <RouterLink :to="sourceLink(reservationSource)">查看原文</RouterLink></p>
    </details>
    <p v-else>当前缺少适用的已发布预约条款。请联系资源服务中心核实审批要求。</p>
    <section v-if="available.length" aria-label="可用场地">
      <h3>可用场地 <span class="soft-tag">{{ available.length }} 间</span></h3>
      <p>查询于 {{ checkedAt }}。提交前将再次检查时段。</p>
      <ul class="portal-list assistant-room-list">
        <li v-for="item in available.slice(0, visibleCount)" :key="item.room.id">
          <div class="assistant-result-top">
            <div class="booking-room"><RoomTag :room="item.room"/><strong>{{ item.room.name }}</strong></div>
            <strong class="assistant-result-time">{{ clock(startMinute) }}–{{ clock(startMinute + Number(state.conditions.duration)) }}</strong>
            <span class="soft-tag">{{ item.room.autoApprove ? '自动通过' : '提交审核' }}</span>
          </div>
          <p>{{ item.room.capacity }} 座 <template v-if="item.room.equipment.length">· {{ item.room.equipment.join('、') }}</template></p>
          <div class="assistant-result-actions">
          <details>
            <summary>查看当日时段</summary>
            <div class="portal-segments" aria-hidden="true">
              <span v-for="seg in item.segments" :key="seg.start" :data-kind="seg.kind" :style="{flexGrow:seg.end-seg.start}"></span>
            </div>
            <ul><li v-for="seg in item.segments" :key="seg.start">{{ clock(seg.start) }}–{{ clock(seg.end) }} · {{ segmentLabels[seg.kind] }}</li></ul>
          </details>
          <RouterLink class="secondary" :to="reservationLink(item)">选择此场地 <ArrowUpRight :size="15" aria-hidden="true"/></RouterLink>
          </div>
        </li>
      </ul>
      <button v-if="visibleCount < available.length" type="button" @click="visibleCount += 6">显示更多场地</button>
    </section>
    </template>
    <section v-else class="assistant-preview" aria-label="当前可用场地预览">
      <div class="assistant-preview-heading"><h3>现在可用的教室</h3><span v-if="previewRooms" class="soft-tag">{{ previewRooms.length }} 间</span></div>
      <p>演示时刻 {{ clock(NOW) }} 起连续 60 分钟 · 8 人 · 需要投影</p>
      <p v-if="previewFailure" role="status">暂时无法加载空间预览，可在对话中查询。</p>
      <p v-else-if="!previewRooms" role="status">正在查询当前空闲教室…</p>
      <p v-else-if="!previewRooms.length" role="status">当前没有满足以上条件的教室。</p>
      <ul v-else class="portal-list assistant-room-list">
        <li v-for="item in previewRooms.slice(0,2)" :key="item.room.id">
          <div class="assistant-result-top"><div class="booking-room"><RoomTag :room="item.room"/><strong>{{ item.room.name }}</strong></div><strong class="assistant-result-time">{{ clock(NOW) }}–{{ clock(NOW+60) }}</strong></div>
          <div class="assistant-result-actions"><p>{{ item.room.capacity }} 座 · {{ item.room.equipment.join('、') }}</p><RouterLink class="secondary" :to="{path:'/reservation',query:{room:item.room.id,date:TODAY,start:NOW,duration:60,people:8,projector:1}}">选择此场地 <ArrowUpRight :size="15" aria-hidden="true"/></RouterLink></div>
        </li>
      </ul>
    </section>
  </div>
  </div>
</section>
</template>
