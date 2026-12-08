<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { attendanceApi, type AttendancePublishSession, type TeachingAttendanceTask } from '../../services/apiContracts'
import { addDays, campusDate, clock, dayLabel, isDate } from '../../services/time'

const route = useRoute()
const today = campusDate()
const date = ref(today)
const sessions = ref<AttendancePublishSession[]>([])
const tasks = ref<TeachingAttendanceTask[]>([])
const sessionId = ref('')
const opens = ref('')
const closes = ref('')
const loading = ref(false)
const publishing = ref(false)
const loadError = ref('')
const publishError = ref('')
const receipt = ref<TeachingAttendanceTask>()
const selected = computed(() => sessions.value.find(item => item.classSessionId === sessionId.value))
const taskLabels: Record<string, string> = { NOT_STARTED: '待开始', OPEN: '签到中', CLOSED: '已结束', CANCELLED: '已取消' }
let loadId = 0

function label(item: AttendancePublishSession) {
  return `${dayLabel(item.sessionDate)} ${clock(item.startMinute)}–${clock(item.endMinute)} · ${item.courseName} · ${item.classCode}`
}

async function load() {
  const run = ++loadId
  loadError.value = ''
  loading.value = true
  try {
    const [available, recent] = await Promise.all([attendanceApi.publishableSessions(date.value), attendanceApi.recentTasks()])
    if (run !== loadId) return
    sessions.value = available
    tasks.value = recent.items
    if (!available.some(item => item.classSessionId === sessionId.value)) sessionId.value = ''
    const onDate = available.filter(item => item.sessionDate === date.value)
    if (!sessionId.value && onDate.length === 1) sessionId.value = onDate[0].classSessionId
  } catch (error) {
    if (run === loadId) loadError.value = error instanceof Error ? error.message : '考勤暂时无法加载'
  } finally {
    if (run === loadId) loading.value = false
  }
}

watch(() => route.query.date, value => {
  date.value = typeof value === 'string' && isDate(value) && value >= today ? value : today
}, { immediate: true })

watch(date, value => {
  sessionId.value = ''
  sessions.value = []
  publishError.value = ''
  if (isDate(value) && value >= today) {
    void load()
  } else {
    loadId++
    loading.value = false
    loadError.value = ''
  }
}, { immediate: true })

watch(selected, item => {
  opens.value = item ? clock(item.startMinute) : ''
  closes.value = item ? clock(Math.min(item.endMinute, 1439)) : ''
  publishError.value = ''
})

async function publish() {
  const course = selected.value
  if (loading.value || publishing.value || !course) return
  publishError.value = ''
  receipt.value = undefined
  if (!opens.value || !closes.value || opens.value >= closes.value) {
    publishError.value = '签到结束时间必须晚于开始时间。'
    return
  }
  if (opens.value >= clock(course.endMinute) || closes.value <= clock(course.startMinute)) {
    publishError.value = '签到时段需与这节课的上课时间重叠。'
    return
  }
  const startsAt = course.sessionDate + 'T' + opens.value
  const endsAt = course.sessionDate + 'T' + closes.value
  publishing.value = true
  try {
    const result = await attendanceApi.publish({
      classSessionId: course.classSessionId,
      teachingClassId: course.teachingClassId,
      opensAt: startsAt,
      closesAt: endsAt,
    })
    receipt.value = result.task
    tasks.value = [result.task, ...tasks.value.filter(item => item.id !== result.task.id)].slice(0, 20)
    sessions.value = sessions.value.filter(item => item.classSessionId !== course.classSessionId)
    sessionId.value = ''
    await load()
  } catch (error) {
    const message = error instanceof Error ? error.message : '发布失败，请重试'
    await load()
    const saved = tasks.value.find(item => item.classSessionId === course.classSessionId
      && item.opensAt.slice(0, 16) === startsAt && item.closesAt.slice(0, 16) === endsAt)
    if (saved) receipt.value = saved
    else publishError.value = message
  } finally {
    publishing.value = false
  }
}
</script>

<template>
  <section class="teaching-attendance">
    <header class="campus-page-head"><h1>教学考勤</h1></header>
    <div class="attendance-layout">
      <form class="paper attendance-card" @submit.prevent="publish">
        <h2>发布考勤</h2>
        <label>查找课次的起始日期 <input v-model="date" type="date" :min="today" :disabled="publishing" required></label>
        <p v-if="loading" class="muted" role="status">正在读取考勤信息…</p>
        <p v-else-if="date && !loadError && !sessions.length" class="muted">
          {{ dayLabel(date) }}至{{ dayLabel(addDays(date, 6)) }}没有可发布考勤的课次。可以换个日期查看。
        </p>
        <template v-if="sessions.length && !loadError">
          <label>教学课次
            <select v-model="sessionId" :disabled="loading || publishing" required>
              <option value="">选择一节课</option>
              <option v-for="item in sessions" :key="item.classSessionId" :value="item.classSessionId">{{ label(item) }}</option>
            </select>
          </label>
          <template v-if="selected">
            <div class="attendance-times">
              <label>签到开始 <input v-model="opens" type="time" :disabled="publishing" required></label>
              <label>签到截止 <input v-model="closes" type="time" :disabled="publishing" required></label>
            </div>
            <button class="primary" type="submit" :disabled="loading || publishing">{{ publishing ? '正在发布…' : '确认发布考勤' }}</button>
          </template>
        </template>
        <p v-if="publishError" class="feedback warn" role="alert">{{ publishError }}</p>
        <p v-if="receipt" class="feedback" role="status">已发布「{{ receipt.courseName }}」的签到任务，{{ receipt.opensAt.slice(11, 16) }}–{{ receipt.closesAt.slice(11, 16) }} 可签到。</p>
        <div v-if="loadError" role="alert">
          <p class="feedback warn">{{ loadError }}</p>
          <button class="secondary" type="button" :disabled="loading || publishing" @click="load">重试</button>
        </div>
      </form>
      <section class="paper attendance-card">
        <h2>最近发布</h2>
        <ul v-if="tasks.length" class="published-tasks">
          <li v-for="task in tasks" :key="task.id">
            <strong>{{ task.courseName }}</strong>
            <span>{{ taskLabels[task.status] ?? task.status }}</span>
            <small>{{ dayLabel(task.sessionDate) }} {{ task.opensAt.slice(11, 16) }}–{{ task.closesAt.slice(11, 16) }} · {{ task.classCode }}</small>
          </li>
        </ul>
        <p v-else-if="!loading && !loadError" class="muted">还没有发布考勤。</p>
      </section>
    </div>
  </section>
</template>

<style scoped>
.teaching-attendance h1 { margin-bottom: 18px; }
.attendance-layout { display: grid; grid-template-columns: minmax(0, 1.3fr) minmax(0, 1fr); gap: 16px; align-items: start; }
.attendance-card { padding: clamp(16px, 3vw, 28px); display: grid; gap: 14px; min-width: 0; }
.attendance-card :is(h2, p) { margin: 0; }
.attendance-card label { display: grid; gap: 5px; min-width: 0; font-weight: 600; }
.attendance-card :is(select, input) { width: 100%; min-width: 0; }
.attendance-card button { justify-self: start; }
.attendance-times { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.published-tasks { list-style: none; margin: 0; padding: 0; }
.published-tasks li { display: grid; grid-template-columns: 1fr auto; gap: 4px 8px; padding: 10px 0; border-top: 1px solid #d8e4f1; }
.published-tasks li small { grid-column: 1 / -1; }
@media (max-width: 760px) { .attendance-layout { grid-template-columns: minmax(0, 1fr); } }
</style>
