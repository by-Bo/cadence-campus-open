<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  ArrowRight, ArrowUpRight, Bell, BookOpen, CalendarDays, CheckSquare, ChevronLeft, ChevronRight,
  Clock3, DoorOpen, MapPin, Plus, RotateCcw, UsersRound,
} from 'lucide-vue-next'
import { getHomeSchedule, storageKey } from '../features/academic/academic'
import { postedAnnouncements } from '../features/portal/model'
import { BOOK_KEY, ROOMS_KEY, campus, rooms } from '../services/campus'
import { campusApi, portalApi, type PortalHome, type PortalGuide, type PortalNotice } from '../services/apiContracts'
import { realSession } from '../services/realSession'
import { bookingLabels } from '../services/schedule'
import { addDays, clock, dayLabel, monday, NOW, TODAY, LAST_DAY, OPEN, CLOSE } from '../services/time'
import type { Availability, EventItem, HomeData, Receipt } from '../services/types'
import type { RouteLocationRaw } from 'vue-router'

const props = defineProps<{ live?: boolean }>()

function campusClock() {
  const now = new Date()
  const timeZone = 'Asia/Shanghai'
  const date = new Intl.DateTimeFormat('sv-SE', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(now)
  const time = new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(now)
  const [hour, minute] = time.split(':').map(Number)
  return { date, minutes: hour! * 60 + minute! }
}

const liveClock = ref(campusClock())
const today = computed(() => props.live ? liveClock.value.date : TODAY)
const nowMinute = computed(() => props.live ? liveClock.value.minutes : NOW)
const timeMarker = computed(() => Math.min(CLOSE, Math.max(OPEN, nowMinute.value)))
const asset = import.meta.env.BASE_URL + 'images/classroom-illustration.webp'
const home = ref<HomeData>()
const selectedDate = ref(today.value)
const view = ref<'day' | 'week'>('day')
const playhead = ref(timeMarker.value)
const scroller = ref<HTMLElement>()
const availability = ref<Availability[]>([])
const failure = ref('')
const availabilityStatus = ref<'loading' | 'ready' | 'failed'>('loading')
const ticks = [OPEN, 600, 720, 840, 960, 1080, 1200, CLOSE]
const firstDate = addDays(TODAY, -7)
const liveHome = ref<PortalHome>()
const liveNotices = ref<PortalNotice[]>()
const liveGuides = ref<PortalGuide[]>()
const liveReceipts = ref<Receipt[]>()
const publicationErrors = ref({ notices: false, guides: false, receipts: false })
const weekCounts = ref<Record<string, number | null>>({})
const canBook = computed(() => !props.live || realSession.value?.activeRole === 'student')
let request = 0
let weekRequest = 0
let publicationRequest = 0
let clockTimer: ReturnType<typeof setInterval> | undefined

async function refreshLive(version: number, day: string) {
  liveHome.value = undefined
  failure.value = ''
  availabilityStatus.value = 'loading'
  availability.value = []
  const homeRequest = portalApi.home(day).then(result => {
    if (version === request) liveHome.value = result
  }).catch(() => {
    if (version === request) failure.value = '暂时无法读取这一天的日程。'
  })
  async function nextRooms() {
    if (day < today.value) return []
    const search = (date: string) => campusApi.searchRooms({ date, duration: 30, people: 1, projector: false })
    const result = await search(day)
    if (version !== request || day !== today.value || result.rooms.some(room => roomTime(room) !== undefined)) {
      return result.rooms
    }
    return (await search(addDays(day, 1))).rooms
  }
  await Promise.all([
    homeRequest,
    nextRooms().then(rooms => {
      if (version !== request) return
      availability.value = rooms
      availabilityStatus.value = 'ready'
    }).catch(() => {
      if (version === request) availabilityStatus.value = 'failed'
    }),
  ])
}

async function loadPublications() {
  const version = ++publicationRequest
  const [notices, guides, receipts] = await Promise.allSettled([
    portalApi.notices({ page: 1, size: 2 }),
    portalApi.guides({ page: 1, size: 1 }),
    campusApi.myReservations({ page: 1, size: 3 }),
  ])
  if (version !== publicationRequest) return
  if (notices.status === 'fulfilled') liveNotices.value = notices.value.items
  if (guides.status === 'fulfilled') liveGuides.value = guides.value.items
  if (receipts.status === 'fulfilled') liveReceipts.value = receipts.value.items
  publicationErrors.value = {
    notices: notices.status === 'rejected',
    guides: guides.status === 'rejected',
    receipts: receipts.status === 'rejected',
  }
}

async function refresh() {
  const version = ++request
  const day = selectedDate.value
  if (props.live) return refreshLive(version, day)
  const activeRooms = rooms.filter(room => room.enabled !== false).slice(0, 2)
  availabilityStatus.value = 'loading'
  availability.value = []
  const [profile, space] = await Promise.allSettled([
    campus.getHome(),
    day < TODAY ? Promise.resolve([]) : Promise.all(activeRooms.map(room => campus.getAvailability(room.id, day))),
  ])
  if (request !== version) return
  if (profile.status === 'fulfilled') {
    home.value = profile.value
    failure.value = ''
  } else failure.value = '暂时无法读取校园日程。'
  if (space.status === 'fulfilled') {
    availability.value = space.value
    availabilityStatus.value = 'ready'
  } else availabilityStatus.value = 'failed'
}
function refreshOnChange(event: StorageEvent) {
  if ([BOOK_KEY, ROOMS_KEY, storageKey].some(key => key === event.key)) void refresh()
}
watch(selectedDate, date => {
  playhead.value = date === today.value ? timeMarker.value : OPEN
  void refresh()
}, { immediate: true })
watch(today, (day, previous) => {
  if (selectedDate.value === previous) selectedDate.value = day
})
watch(timeMarker, (minute, previous) => {
  if (isToday.value && playhead.value === previous) playhead.value = minute
})
onMounted(() => {
  if (props.live) {
    void loadPublications()
    clockTimer = setInterval(() => { liveClock.value = campusClock() }, 15_000)
  } else {
    window.addEventListener('storage', refreshOnChange)
  }
})
onUnmounted(() => {
  request++
  weekRequest++
  publicationRequest++
  if (clockTimer) clearInterval(clockTimer)
  window.removeEventListener('storage', refreshOnChange)
})

const isToday = computed(() => selectedDate.value === today.value)
const isNowMarker = computed(() => isToday.value && playhead.value === timeMarker.value)
const previewMinute = computed(() => isNowMarker.value ? nowMinute.value : playhead.value)
const calendar = computed(() => props.live ? undefined :
  getHomeSchedule(selectedDate.value, id => rooms.find(room => room.id === id)?.name ?? (id === 'T3-201' ? '教三楼 201' : id)))
const teachingWeek = computed(() => props.live ? liveHome.value?.week : calendar.value?.week)
const schedule = computed<EventItem[]>(() => {
  if (props.live) {
    const courses: EventItem[] = (liveHome.value?.schedule ?? []).map(item => ({
      id: item.id, title: item.title, location: item.location || '教室待定',
      start: item.start, end: item.end, type: '课程',
    }))
    const reservations: EventItem[] = (liveHome.value?.receipts ?? [])
      .filter(item => ['confirmed', 'in_use', 'completed'].includes(item.status))
      .map(item => ({ title: item.purpose, location: item.roomId, start: item.start, end: item.start + item.duration, type: '讨论' }))
    return [...courses, ...reservations].sort((a, b) => a.start - b.start)
  }
  if (isToday.value) return home.value?.schedule ?? []
  const bookings = (home.value?.receipts ?? [])
    .filter(item => item.date === selectedDate.value && ['confirmed', 'in_use', 'completed'].includes(item.status))
    .map((item): EventItem => ({
      title: item.purpose, location: rooms.find(room => room.id === item.roomId)?.name ?? item.roomId,
      start: item.start, end: item.start + item.duration, type: '讨论',
    }))
  return [...(calendar.value?.events ?? []), ...bookings].sort((a, b) => a.start - b.start)
})
const current = computed(() => schedule.value.find(event => event.start <= previewMinute.value && previewMinute.value < event.end))
const upcoming = computed(() => schedule.value.find(event => event.start > previewMinute.value))
const featured = computed(() => current.value ?? upcoming.value)
const used = computed(() => featured.value ? Math.max(0, previewMinute.value - featured.value.start) : 0)
const duration = computed(() => featured.value ? featured.value.end - featured.value.start : 0)
const progress = computed(() => duration.value ? Math.round(used.value / duration.value * 100) : 0)
const weekStart = computed(() => monday(selectedDate.value))
const weekDates = computed(() => Array.from({ length: 7 }, (_, day) => addDays(weekStart.value, day)))
watch([view, weekStart], async ([mode]) => {
  if (!props.live || mode !== 'week') return
  const version = ++weekRequest
  weekCounts.value = {}
  await Promise.all(weekDates.value.map(async date => {
    try {
      const day = liveHome.value?.date === date ? liveHome.value : await portalApi.home(date)
      if (version === weekRequest) weekCounts.value[date] = day.schedule.length
    } catch {
      if (version === weekRequest) weekCounts.value[date] = null
    }
  }))
})
function countLabel(date: string) {
  if (!props.live) return getHomeSchedule(date).events.length + ' 节课'
  const count = weekCounts.value[date]
  return count === undefined ? '读取中…' : count === null ? '读取失败' : count + ' 节课'
}

const shownReceipts = computed(() => props.live
  ? liveReceipts.value ?? []
  : (home.value?.receipts.filter(receipt => receipt.status === 'pending') ?? []).slice(0, 3))
const courseList = computed<RouteLocationRaw>(() => ({
  path: '/p/M09', query: { semester: props.live ? liveHome.value?.semesterId : undefined },
}))
function courseLink(item: EventItem): RouteLocationRaw | undefined {
  if (!item.id) return
  if (!props.live) return { path: '/p/M10', query: { id: item.id } }
  const section = liveHome.value?.schedule.find(event => event.id === item.id)
  return section?.teachingClassId && liveHome.value?.semesterId
    ? { path: '/p/M10', query: { id: section.teachingClassId, semester: liveHome.value.semesterId } }
    : courseList.value
}
const pct = (minute: number) => (minute - OPEN) / (CLOSE - OPEN) * 100 + '%'
const timeline = computed(() => schedule.value.filter(event => event.start < CLOSE && event.end > OPEN))
const firstFree = computed(() => {
  if (!canBook.value || selectedDate.value < today.value) return
  const minimum = Math.max(playhead.value, isToday.value ? nowMinute.value : OPEN)
  const lastEvent = (start: number, end: number) => timeline.value.some(event => event.start < end && event.end > start)
  for (let start = Math.ceil(minimum / 5) * 5; start + 30 <= CLOSE; start += 5) {
    if (lastEvent(start, start + 30)) continue
    const room = availability.value.find(entry => entry.date === selectedDate.value
      && entry.segments.some(slot => slot.kind === 'free' && slot.start <= start && slot.end >= start + 30))
    if (room) {
      const end = Math.min(start + 120, room.segments.find(slot => slot.kind === 'free' && slot.start <= start && slot.end >= start + 30)!.end,
        timeline.value.filter(event => event.start > start).reduce((nearest, event) => Math.min(nearest, event.start), CLOSE))
      return { room: room.room.id, start, end }
    }
  }
})
function returnToNow() {
  selectedDate.value = today.value
  view.value = 'day'
  playhead.value = timeMarker.value
}
function moveDate(step: number) {
  const nextDate = addDays(selectedDate.value, step)
  if (props.live || (nextDate >= firstDate && nextDate <= LAST_DAY)) selectedDate.value = nextDate
}
function roomTime(room: Availability) {
  if (room.date < today.value) return
  const minimum = Math.ceil(Math.max(room.date === selectedDate.value ? playhead.value : OPEN,
    room.date === today.value ? nowMinute.value : OPEN) / 5) * 5
  const slot = room.segments.find(slot => slot.kind === 'free' && slot.end >= Math.max(slot.start, minimum) + 30)
  return slot ? Math.max(slot.start, minimum) : undefined
}
const roomCards = computed(() => props.live
  ? availability.value.flatMap(room => {
    const start = roomTime(room)
    return start === undefined ? [] : [{ room, start }]
  }).sort((a, b) => a.start - b.start).slice(0, 2).map(item => item.room)
  : availability.value)

function reserve(room?: string, start?: number, length?: number, day = selectedDate.value): RouteLocationRaw {
  const date = day < today.value ? today.value : day
  if (!props.live) return { path: '/reservation', query: { date, room, start, duration: length } }
  if (!canBook.value) return { path: '/p/M37' }
  return { path: room ? '/p/M23' : '/p/M22', query: { date, room, start, duration: length } }
}
function roomReservation(entry: Availability): RouteLocationRaw {
  const start = roomTime(entry)
  return reserve(entry.room.id, start, start === undefined ? undefined : 30, entry.date)
}
function roomStatus(entry: Availability) {
  const start = roomTime(entry)
  if (start === undefined) return '暂无连续空闲'
  if (entry.date !== selectedDate.value) return dayLabel(entry.date, { month: 'numeric', day: 'numeric' }) + ' ' + clock(start) + ' 起可约'
  return start === playhead.value ? '当前可约' : clock(start) + ' 起可约'
}
function itemDescription(event: EventItem) {
  return event === current.value ? '进行中' : event.end <= previewMinute.value ? '已结束' : event === upcoming.value ? '下一项' : '待开始'
}
function minutesText(minutes: number) {
  const hours = Math.floor(minutes / 60)
  return hours ? hours + ' 小时 ' + minutes % 60 + ' 分' : minutes + ' 分钟'
}
function keepPlayheadVisible() {
  const viewport = scroller.value
  if (!viewport || viewport.scrollWidth <= viewport.clientWidth) return
  const fraction = (playhead.value - OPEN) / (CLOSE - OPEN)
  const marker = 14 + (viewport.scrollWidth - 28) * fraction
  viewport.scrollLeft = Math.max(0, marker - viewport.clientWidth * .38)
}
watch([home, liveHome, selectedDate, view, playhead], keepPlayheadVisible, { flush: 'post' })
onMounted(() => window.addEventListener('resize', keepPlayheadVisible))
onUnmounted(() => window.removeEventListener('resize', keepPlayheadVisible))
</script>

<template>
<div v-if="failure && !live" class="paper admin-panel" role="alert">{{failure}} <button class="secondary" type="button" @click="refresh">重试</button></div>
<div v-else-if="home || live" class="campus-dashboard">
  <header class="campus-heading">
    <div class="campus-title">
      <p class="campus-eyebrow">{{live && realSession?.activeRole === 'teacher' ? '教师工作台' : '学生工作台'}}</p>
      <h1>校园首页</h1>
    </div>
    <div class="campus-date"><CalendarDays :size="21" aria-hidden="true"/> <span>{{dayLabel(selectedDate)}}</span><span v-if="teachingWeek" class="campus-week">第 {{teachingWeek}} 教学周</span></div>
  </header>

  <section class="rhythm-panel" aria-labelledby="rhythm-title">
    <div class="rhythm-heading">
      <div class="rhythm-heading-left">
        <h2 id="rhythm-title"><Clock3 :size="27" aria-hidden="true"/> {{isToday ? '今日节律' : '日程节律'}}</h2>
        <select v-model="view" class="rhythm-select" aria-label="日程视图"><option value="day">日视图</option><option value="week">周视图</option></select>
      </div>
      <div class="rhythm-date-control" aria-label="切换日程日期">
        <button type="button" aria-label="前一天" :disabled="!live && selectedDate<=firstDate" @click="moveDate(-1)"><ChevronLeft :size="19"/></button>
        <button type="button" @click="returnToNow">{{isToday?'今天':dayLabel(selectedDate,{month:'numeric',day:'numeric'})}}</button>
        <button type="button" aria-label="后一天" :disabled="!live && selectedDate>=LAST_DAY" @click="moveDate(1)"><ChevronRight :size="19"/></button>
      </div>
    </div>

    <template v-if="view==='day'">
      <div v-if="featured" class="rhythm-feature">
        <div class="feature-course">
          <div class="feature-icon"><component :is="featured.type==='课程'?BookOpen:UsersRound" :size="28"/></div>
          <div><h3>{{featured.title}}</h3><p><MapPin :size="16"/> {{featured.location}}</p></div>
        </div>
        <strong class="feature-time">{{clock(featured.start)}} – {{clock(featured.end)}}</strong>
        <div v-if="current" class="feature-progress">
          <p>进度 <strong>{{progress}}%</strong> <small>（{{used}} / {{duration}} 分钟）</small></p>
          <progress :value="used" :max="duration" aria-label="当前事项进度"></progress>
        </div>
        <div class="feature-left"><Clock3 :size="21"/> {{current ? '剩余 '+minutesText(current.end-previewMinute) : clock(featured.start)+' 开始'}}</div>
      </div>
      <div v-else class="rhythm-feature rhythm-empty"><CalendarDays :size="21"/> {{failure || (live && !liveHome ? '正在读取日程…' : '此时段没有安排')}}</div>
      <div class="rhythm-quick">
        <div v-if="upcoming && current" class="rhythm-next">
          <small>下一项 · {{ clock(upcoming.start) }}</small>
          <strong>{{ upcoming.title }}</strong>
        </div>
        <RouterLink class="campus-book-button" :to="reserve()"><CalendarDays :size="18"/>{{canBook ? '预约教室' : '查找空教室'}}</RouterLink>
      </div>
      <div ref="scroller" class="timeline-scroll" aria-label="日程时间轴">
        <div class="timeline">
          <div class="timeline-track">
            <div v-for="(item,i) in timeline" :key="item.id??i" class="timeline-event" :class="[item.type==='课程'?'lesson':'meeting',item===current?'happening':'']" :style="{left:pct(Math.max(OPEN,item.start)),width:'calc('+pct(Math.min(CLOSE,item.end))+' - '+pct(Math.max(OPEN,item.start))+')'}">
              <RouterLink v-if="courseLink(item)" :to="courseLink(item)!"><BookOpen :size="19"/><span><strong>{{item.title}}</strong><small>{{clock(item.start)}}–{{clock(item.end)}}</small></span></RouterLink>
              <div v-else><UsersRound :size="18"/><span><strong>{{item.title}}</strong><small>{{clock(item.start)}}–{{clock(item.end)}}</small></span></div>
            </div>
            <RouterLink v-if="firstFree" class="timeline-book" :style="{left:pct(firstFree.start),width:'calc('+pct(firstFree.end)+' - '+pct(firstFree.start)+')'}" :to="reserve(firstFree.room,firstFree.start,firstFree.end-firstFree.start)" aria-label="预约此空闲时段"><Plus :size="20"/>预约</RouterLink>
            <span class="timeline-needle" :class="{ 'near-start':playhead<OPEN+45, 'near-end':playhead>CLOSE-45 }" :style="{left:pct(playhead)}"><strong>{{isNowMarker?'现在':'预览'}} {{clock(previewMinute)}}</strong></span>
          </div>
          <div class="timeline-scale" aria-hidden="true"><span v-for="tick in ticks" :key="tick" :style="{left:pct(tick)}">{{clock(tick)}}</span></div>
        </div>
      </div>
      <div class="timeline-controls">
        <label class="timeline-scrubber"><span>预览时刻</span><input type="range" v-model.number="playhead" :min="OPEN" :max="CLOSE" step="5" :aria-valuetext="clock(playhead)"></label>
        <button type="button" class="rhythm-reset" :disabled="isNowMarker" @click="returnToNow"><RotateCcw :size="15"/>回到现在</button>
      </div>
      <div class="timeline-legend" aria-label="时间轴图例"><span><i class="legend-lesson"></i>课程</span><span><i class="legend-meeting"></i>讨论</span><span><i class="legend-book"></i>可预约</span><span><i class="legend-free"></i>个人空闲</span><span><i class="legend-now"></i>预览时刻</span></div>
    </template>
    <div v-else class="rhythm-week"><button v-for="date in weekDates" :key="date" type="button" :aria-pressed="date===selectedDate" :disabled="!live && (date<firstDate||date>LAST_DAY)" @click="selectedDate=date;view='day'"><span>{{dayLabel(date,{weekday:'short'})}}</span><strong>{{date.slice(-2)}}</strong><small>{{countLabel(date)}}</small></button></div>
  </section>

  <div class="campus-overview">
    <section class="campus-card">
      <header class="campus-card-head"><h2><CalendarDays/>{{isToday?'今日日程':'选中日期日程'}}</h2><RouterLink :to="courseList">查看课表 <ArrowRight :size="16"/></RouterLink></header>
      <div v-if="failure" class="campus-card-empty" role="alert">{{failure}} <button class="text-btn" type="button" @click="refresh">重试</button></div>
      <div v-else-if="live && !liveHome" class="campus-card-empty" role="status">正在读取该日期的日程…</div>
      <div v-else-if="!schedule.length" class="campus-card-empty">该日期暂无课程或已确认的预约。</div>
      <div v-for="(item,index) in schedule" :key="item.id??index" class="campus-agenda" :class="{live:item===current}">
        <div class="campus-agenda-time"><b>{{clock(item.start)}}</b><span>{{clock(item.end)}}</span></div>
        <div class="campus-agenda-title"><RouterLink v-if="courseLink(item)" :to="courseLink(item)!">{{item.title}}</RouterLink><strong v-else>{{item.title}}</strong><small>{{item.location}}</small></div>
        <span class="agenda-chip" :class="{live:item===current,upcoming:item===upcoming}">{{itemDescription(item)}}</span>
      </div>
    </section>
    <section class="campus-card">
      <header class="campus-card-head"><h2><DoorOpen/>教室与空间</h2><RouterLink :to="reserve()">更多空间 <ArrowRight :size="16"/></RouterLink></header>
      <div v-if="roomCards.length" class="campus-rooms">
        <RouterLink v-for="(entry,i) in roomCards" :key="entry.room.id" :to="roomReservation(entry)" class="campus-room" :class="{alternate:i%2}">
          <img :src="asset" alt="" loading="lazy">
          <span class="campus-room-label"><strong>{{entry.room.name}}</strong><small :class="{open:entry.date===selectedDate && roomTime(entry)===playhead}">{{roomStatus(entry)}}</small></span><ArrowUpRight :size="18"/>
        </RouterLink>
      </div>
      <p v-else class="campus-card-empty">{{availabilityStatus==='loading'?'查询教室中…':availabilityStatus==='failed'?'暂时无法查询教室':selectedDate<today?'该日期已过，仍可查看未来场地。':'该日期的剩余时段暂无可预约教室。'}}</p>
      <RouterLink class="campus-book-button campus-book-desktop" :class="{ 'week-book': view==='week' }" :to="reserve()"><CalendarDays :size="19"/>{{canBook ? '预约教室' : '查找空教室'}}</RouterLink>
    </section>
    <section class="campus-card">
      <header class="campus-card-head"><h2><CheckSquare/>待办与进展</h2><RouterLink v-if="canBook" to="/p/M24">我的预约 <ArrowRight :size="16"/></RouterLink></header>
      <RouterLink v-for="item in shownReceipts" :key="item.id" class="campus-task" :to="canBook ? {path:'/p/M25',query:{id:item.id}} : '/p/M37'">
        <Clock3 :size="20"/><div><strong>{{item.purpose}}</strong><small>{{bookingLabels[item.status] ?? item.status}} · {{live ? dayLabel(item.date,{month:'numeric',day:'numeric'}) + ' ' : ''}}{{clock(item.start)}}–{{clock(item.start+item.duration)}}</small></div><ChevronRight :size="16"/>
      </RouterLink>
      <div v-if="!shownReceipts.length" class="campus-task campus-task-empty">
        <CheckSquare :size="20"/>
        <div>
          <strong>{{live ? (publicationErrors.receipts ? '预约进展读取失败' : liveReceipts ? '暂无预约记录' : '读取预约进展中…') : '暂无待审核预约'}}</strong>
          <small v-if="!live || (liveReceipts && !publicationErrors.receipts)">提交后可在这里查看进度。</small>
        </div>
      </div>
      <template v-if="live">
        <RouterLink v-for="item in liveNotices" :key="item.id" class="campus-task" :to="{path:'/p/M06',query:{id:item.id}}">
          <Bell :size="20"/><div><strong>{{item.title}}</strong><small>公告<template v-if="item.publishedAt"> · {{item.publishedAt.slice(0,10)}}</template></small></div><ChevronRight :size="16"/>
        </RouterLink>
        <RouterLink v-for="item in liveGuides" :key="item.versionId" class="campus-task" :to="{path:'/p/M08',query:{id:item.versionId}}">
          <BookOpen :size="20"/><div><strong>{{item.title}}</strong><small>办事指南</small></div><ChevronRight :size="16"/>
        </RouterLink>
        <p v-if="publicationErrors.notices || publicationErrors.guides" class="campus-card-empty" role="status">部分校园动态暂时无法读取。</p>
        <div class="campus-task-links">
          <RouterLink to="/p/M05">全部公告 <ArrowRight :size="15"/></RouterLink>
          <RouterLink to="/p/M07">全部指南 <ArrowRight :size="15"/></RouterLink>
        </div>
      </template>
      <template v-else>
        <RouterLink v-for="item in postedAnnouncements.slice(0,2)" :key="item.id" class="campus-task" :to="'/p/M06?id='+item.id">
          <Bell :size="20"/><div><strong>{{item.title}}</strong><small>{{item.department}}</small></div><ChevronRight :size="16"/>
        </RouterLink>
      </template>
    </section>
  </div>
</div>
<p v-else class="paper admin-panel" role="status">正在读取首页…</p>
</template>
