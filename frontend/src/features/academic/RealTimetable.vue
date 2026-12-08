<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowLeft, ArrowUpRight, CalendarDays, ChevronLeft, ChevronRight, MapPin } from 'lucide-vue-next'
import { useRoute } from 'vue-router'
import { addDays, campusDate, dayLabel, isDate, monday } from '../../services/time'
import { portalApi } from '../../services/apiContracts'
import { request } from '../../services/api'
import { realSession } from '../../services/realSession'
import CourseMaterials from '../real-campus/CourseMaterials.vue'

interface Lesson {
  scheduleId: string
  semesterId: string
  teachingClassId: string
  classCode: string
  courseName: string
  teacherName: string | null
  roomName: string | null
  roomCode: string | null
  bizDate: string
  startTime: string
  endTime: string
}

const props = defineProps<{ page: 'M09' | 'M10' }>()
const route = useRoute()
const today = campusDate()
const date = ref(today)
const semester = ref<string>()
const lessons = ref<Lesson[]>([])
const busy = ref(false)
const failure = ref('')
const courseId = computed(() => typeof route.query.id === 'string' ? route.query.id : '')
const explicitSemester = computed(() => typeof route.query.semester === 'string' ? route.query.semester : undefined)
const teacher = computed(() => realSession.value?.activeRole === 'teacher')
const weekStart = computed(() => monday(date.value))
const week = computed(() => Array.from({ length: 7 }, (_, index) => {
  const day = addDays(weekStart.value, index)
  return { day, lessons: lessons.value.filter(item => item.bizDate === day) }
}))
const dayLessons = computed(() => lessons.value.filter(item => item.bizDate === date.value))
const course = computed(() => lessons.value.filter(item => item.teachingClassId === courseId.value))
const summary = computed(() => course.value[0])
const semesterCache = new Map<string, Lesson[]>()
let requestId = 0

async function load(reload = false) {
  const id = ++requestId
  busy.value = true
  failure.value = ''
  try {
    const target = explicitSemester.value || (await portalApi.home(date.value)).semesterId
    if (id !== requestId) return
    semester.value = target || undefined
    if (!target) {
      lessons.value = []
      return
    }
    let rows = reload ? undefined : semesterCache.get(target)
    if (!rows) {
      const endpoint = teacher.value ? '/api/mobile/my-teaching-schedule' : '/api/mobile/my-schedule'
      rows = await request<Lesson[]>(endpoint, { query: { semesterId: target } })
      if (id !== requestId) return
      semesterCache.set(target, rows)
    }
    lessons.value = rows
  } catch (error) {
    if (id !== requestId) return
    lessons.value = []
    failure.value = error instanceof Error ? error.message : '课表暂时无法加载'
  } finally {
    if (id === requestId) busy.value = false
  }
}
watch(() => route.query.date, value => {
  if (typeof value === 'string' && isDate(value)) date.value = value
}, { immediate: true })
watch([explicitSemester, weekStart], () => void load(), { immediate: true })
function moveWeek(step: number) {
  date.value = addDays(date.value, step * 7)
}
function courseLink(item: Lesson) {
  return { path: '/p/M10', query: { id: item.teachingClassId, semester: item.semesterId, date: item.bizDate } }
}
const time = (value: string) => value.slice(0, 5)
const room = (item: Lesson) => item.roomName || item.roomCode || '教室待定'
</script>

<template>
  <section class="campus-study">
    <header class="campus-page-head">
      <div>
        <RouterLink v-if="page === 'M10'" class="back-link" :to="{path:'/p/M09', query:{semester, date}}"><ArrowLeft :size="16"/> 我的课表</RouterLink>
        <h1>{{ page === 'M10' ? summary?.courseName || '课程详情' : teacher ? '我的教学课表' : '我的课表' }}</h1>
        <p v-if="page === 'M10' && summary?.teacherName">{{ summary.teacherName }} · {{ summary.classCode }}</p>
      </div>
    </header>
    <div v-if="failure" class="paper campus-state" role="alert">{{ failure }} <button type="button" class="secondary" @click="load(true)">重试</button></div>
    <p v-else-if="busy" class="paper campus-state" role="status">正在读取课表…</p>
    <template v-else-if="page === 'M09'">
      <section class="paper study-week">
        <div class="study-week-bar">
          <h2><CalendarDays :size="21"/> {{ dayLabel(weekStart, {month:'numeric', day:'numeric'}) }} – {{ dayLabel(addDays(weekStart, 6), {month:'numeric', day:'numeric'}) }}</h2>
          <div class="study-week-switch">
            <button type="button" aria-label="上一周" @click="moveWeek(-1)"><ChevronLeft :size="18"/></button>
            <button type="button" @click="date = today">本周</button>
            <button type="button" aria-label="下一周" @click="moveWeek(1)"><ChevronRight :size="18"/></button>
          </div>
        </div>
        <p v-if="!semester" class="campus-state">所选日期暂无可查询的学期。</p>
        <template v-else>
          <div class="study-week-grid">
            <section v-for="column in week" :key="column.day" :class="{'study-today': column.day === today}">
              <h3>{{ dayLabel(column.day, {weekday:'short'}) }}<span>{{ column.day.slice(5) }}</span></h3>
              <RouterLink v-for="item in column.lessons" :key="item.scheduleId" :to="courseLink(item)" class="study-lesson">
                <strong>{{ item.courseName }}</strong>
                <small>{{ time(item.startTime) }}–{{ time(item.endTime) }}</small>
                <small>{{ room(item) }}</small>
              </RouterLink>
              <p v-if="!column.lessons.length" class="muted">暂无课程</p>
            </section>
          </div>
          <div class="study-day-view">
            <div class="study-day-picker" role="group" aria-label="选择日期">
              <button v-for="column in week" :key="column.day" type="button" :aria-pressed="column.day === date" @click="date = column.day">
                {{ column.day === today ? '今天' : dayLabel(column.day, {weekday:'short'}) }}
                <strong>{{ column.day.slice(-2) }}</strong>
              </button>
            </div>
            <RouterLink v-for="item in dayLessons" :key="item.scheduleId" :to="courseLink(item)" class="study-lesson">
              <strong>{{ item.courseName }} <ArrowUpRight :size="16" aria-hidden="true"/></strong>
              <small>{{ time(item.startTime) }}–{{ time(item.endTime) }} · {{ room(item) }}</small>
            </RouterLink>
            <p v-if="!dayLessons.length" class="campus-state">这一天没有课程。</p>
          </div>
        </template>
      </section>
    </template>
    <template v-else>
      <CourseMaterials v-if="courseId" :key="courseId" :teaching-class-id="courseId" :can-upload="teacher"/>
      <section v-if="course.length" class="paper campus-state study-sessions">
        <h2>上课安排</h2>
        <ul>
          <li v-for="item in course" :key="item.scheduleId">
            <strong>{{ dayLabel(item.bizDate) }} · {{ time(item.startTime) }}–{{ time(item.endTime) }}</strong>
            <span><MapPin :size="15" aria-hidden="true"/> {{ room(item) }}</span>
          </li>
        </ul>
      </section>
      <p v-else class="paper campus-state">暂无可显示的课程安排。</p>
    </template>
  </section>
</template>

<style scoped>
.study-week { padding: clamp(12px, 2.1vw, 25px); }
.study-week-bar, .study-week-bar h2, .study-week-switch { display: flex; align-items: center; gap: 8px; }
.study-week-bar { justify-content: space-between; flex-wrap: wrap; margin-bottom: 16px; }
.study-week-bar h2 { font-size: clamp(17px, 2.4vw, 25px); }
.study-week-switch button { min-height: 38px; padding: 5px 10px; border-color: #cadcf0; background: #f5f9ff; color: #204879; }
.study-week-grid { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: clamp(5px, .8vw, 11px); }
.study-week-grid > section { min-width: 0; min-height: 175px; padding: 7px; border-radius: 11px; background: #edf4fd; }
.study-week-grid > .study-today { background: #d6eaff; }
.study-week-grid h3 { display: flex; align-items: baseline; justify-content: space-between; gap: 4px; flex-wrap: wrap; margin: 1px 2px 8px; font-size: 14px; }
.study-week-grid h3 span { color: #4a6482; font-size: 12px; }
.study-week-grid p { font-size: 13px; margin: 12px 2px; }
.study-lesson { display: grid; gap: 3px; padding: 9px; margin-bottom: 7px; border-left: 3px solid #4081c3; border-radius: 8px; background: #fff; color: #173b68; text-decoration: none; overflow-wrap: anywhere; }
.study-lesson strong { display: flex; align-items: center; justify-content: space-between; gap: 4px; }
.study-lesson small { color: #436183; }
.study-lesson:hover { background: #f4f9ff; }
.study-day-view { display: none; }
.study-sessions ul { margin: 8px 0 0; padding: 0; list-style: none; }
.study-sessions li { display: flex; align-items: baseline; justify-content: space-between; flex-wrap: wrap; gap: 8px; border-top: 1px solid #dce7f5; padding: 12px 0; }
.study-sessions li span { display: flex; align-items: center; gap: 4px; }
@media (max-width: 780px) {
  .study-week-grid { display: none; }
  .study-day-view { display: grid; gap: 5px; }
  .study-day-picker { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 3px; margin-bottom: 8px; }
  .study-day-picker button { display: grid; min-width: 0; min-height: 44px; padding: 4px 0; border-color: #d0e1f5; background: #f4f8ff; color: #173b68; font-size: 12px; }
  .study-day-picker button[aria-pressed=true] { background: #205a96; color: #fff; }
}
</style>
