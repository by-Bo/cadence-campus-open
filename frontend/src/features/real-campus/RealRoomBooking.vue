<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowLeft, ArrowUpRight, CalendarDays, DoorOpen, MapPin, Search, UsersRound } from 'lucide-vue-next'
import { useRoute } from 'vue-router'
import { campusApi, type RoomSearch } from '../../services/apiContracts'
import { addDays, campusDate, clock, isDate, OPEN, CLOSE } from '../../services/time'
import type { Availability, BookingInput, Receipt, Room } from '../../services/types'
import { bookingLabels } from '../../services/schedule'

const props = defineProps<{ page: 'M22' | 'M23' }>()
const route = useRoute()
const today = campusDate()
const campusHour = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Shanghai', hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
}).format(new Date()).split(':').map(Number)
const currentSlot = Math.max(OPEN, (Math.floor((campusHour[0]! * 60 + campusHour[1]!) / 5) + 1) * 5)
const defaultStart = currentSlot + 60 > CLOSE ? OPEN : currentSlot
const defaultDate = currentSlot + 60 > CLOSE ? addDays(today, 1) : today
const date = ref(defaultDate)
const time = ref(clock(defaultStart))
const duration = ref(60)
const people = ref(2)
const projector = ref(false)
const purpose = ref('')
const availability = ref<Availability>()
const candidates = ref<Availability[]>()
const searched = ref<RoomSearch>()
const displayed = ref(12)
const alternatives = ref<Room[]>([])
const result = ref<Receipt>()
const loading = ref(false)
const submitting = ref(false)
const uncertain = ref(false)
const error = ref('')
const pending = ref<{ key: string; payload: string }>()
let loadId = 0
const roomId = computed(() => typeof route.query.room === 'string' ? route.query.room : '')
const booking = computed(() => props.page === 'M23' && !!roomId.value)

function queryNumber(raw: unknown, fallback: number, min: number, max: number, step = 1) {
  if (typeof raw !== 'string' || !/^\d+$/.test(raw)) return fallback
  const number = Number(raw)
  return number >= min && number <= max && number % step === 0 ? number : fallback
}
const minutes = computed(() => {
  if (!/^\d{2}:\d{2}$/.test(time.value)) return undefined
  const [hours, mins] = time.value.split(':').map(Number)
  return hours! * 60 + mins!
})
function currentSearch(): RoomSearch | undefined {
  const start = minutes.value
  if (!isDate(date.value) || date.value < today || start === undefined || start % 5 !== 0
    || !Number.isInteger(duration.value) || duration.value < 5 || duration.value % 5 !== 0
    || start + duration.value > 1440 || !Number.isInteger(people.value) || people.value < 1) {
    error.value = '请检查日期、开始时间、时长和人数。预约时段按 5 分钟对齐。'
    return
  }
  return { date: date.value, start, duration: duration.value, people: people.value, projector: projector.value }
}

async function search() {
  const conditions = currentSearch()
  if (!conditions) return
  const id = ++loadId
  loading.value = true
  error.value = ''
  try {
    const found = await campusApi.searchRooms(conditions)
    if (id !== loadId) return
    candidates.value = found.rooms
    searched.value = conditions
    displayed.value = 12
  } catch (failure) {
    if (id !== loadId) return
    candidates.value = undefined
    error.value = failure instanceof Error ? failure.message : '暂时无法查询教室'
  } finally {
    if (id === loadId) loading.value = false
  }
}
async function readRoom() {
  const id = ++loadId
  loading.value = true
  error.value = ''
  availability.value = undefined
  try {
    const found = await campusApi.getAvailability(roomId.value, date.value)
    if (id === loadId) availability.value = found
  } catch (failure) {
    if (id === loadId) error.value = failure instanceof Error ? failure.message : '暂时无法读取教室'
  } finally {
    if (id === loadId) loading.value = false
  }
}
watch(() => route.query, query => {
  date.value = typeof query.date === 'string' && isDate(query.date) && query.date >= today ? query.date : defaultDate
  time.value = clock(queryNumber(query.start, defaultStart, 0, 1435, 5))
  duration.value = queryNumber(query.duration, 60, 5, 1440, 5)
  people.value = queryNumber(query.people, 2, 1, Number.MAX_SAFE_INTEGER)
  projector.value = query.projector === 'true'
  pending.value = undefined
  uncertain.value = false
  alternatives.value = []
  purpose.value = ''
  result.value = undefined
  if (booking.value) void readRoom()
  else void search()
}, { immediate: true })

function linkToRoom(room: Room) {
  const conditions = searched.value
  return {
    path: '/p/M23',
    query: {
      room: room.id, date: conditions?.date, start: conditions?.start, duration: conditions?.duration,
      people: conditions?.people, projector: String(conditions?.projector ?? false),
    },
  }
}

async function book() {
  if (!booking.value || submitting.value || uncertain.value || result.value) return
  const conditions = currentSearch()
  if (!conditions || conditions.start === undefined || !purpose.value.trim()) {
    if (!purpose.value.trim()) error.value = '请填写预约用途。'
    return
  }
  const payload: BookingInput = { ...conditions, start: conditions.start, roomId: roomId.value, purpose: purpose.value.trim() }
  const json = JSON.stringify(payload)
  if (pending.value?.payload !== json) pending.value = { key: crypto.randomUUID(), payload: json }
  submitting.value = true
  alternatives.value = []
  error.value = ''
  try {
    const response = await campusApi.submitReservation(payload, pending.value.key)
    if (response.kind === 'success') {
      result.value = response.receipt
      pending.value = undefined
    } else if (response.kind === 'conflict') {
      searched.value = conditions
      alternatives.value = response.alternatives
      error.value = '这个时段刚被占用，请更换教室或时段。'
      pending.value = undefined
    } else {
      uncertain.value = true
      error.value = '暂未收到提交结果，请先查询状态。'
    }
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '预约提交失败'
  } finally {
    submitting.value = false
  }
}
async function checkSubmission() {
  if (!pending.value || submitting.value) return
  submitting.value = true
  try {
    const response = await campusApi.reconcile(pending.value.key)
    if (response.state === 'FOUND' && response.receipt) {
      result.value = response.receipt
      uncertain.value = false
      pending.value = undefined
      error.value = ''
    } else if (response.state === 'NOT_FOUND') {
      uncertain.value = false
      error.value = '目前未查到预约记录，可以重新提交。'
    } else error.value = '预约仍在处理中，请稍后再查。'
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '无法确认预约状态'
  } finally {
    submitting.value = false
  }
}
const freeSlots = computed(() => availability.value?.segments.filter(segment => segment.kind === 'free') ?? [])
</script>

<template>
  <section class="rooms-page">
    <header class="campus-page-head">
      <div>
        <RouterLink v-if="booking" class="back-link" :to="{path:'/p/M22',query:{date}}"><ArrowLeft :size="16"/> 返回场地查询</RouterLink>
        <h1>{{ booking ? availability?.room.name || '预约教室' : '场地预约' }}</h1>
        <p v-if="booking && availability?.room.location"><MapPin :size="16"/> {{ availability.room.location }}</p>
      </div>
      <RouterLink class="secondary" to="/p/M24">我的预约</RouterLink>
    </header>

    <div v-if="result" class="paper campus-state room-confirmation" role="status">
      <h2>预约已提交</h2>
      <p>{{ bookingLabels[result.status] }} · {{ result.date }} {{ clock(result.start) }}–{{ clock(result.start + result.duration) }}</p>
      <RouterLink :to="{path:'/p/M25', query:{id: result.id}}">查看预约详情 <ArrowUpRight :size="15"/></RouterLink>
    </div>

    <div v-else class="rooms-workspace" :class="{ 'rooms-with-detail': booking }">
      <form class="paper room-filters" @submit.prevent="booking ? book() : search()">
        <h2><CalendarDays :size="21"/> {{ booking ? '预约信息' : '查找空教室' }}</h2>
        <fieldset :disabled="submitting || uncertain">
          <label>使用日期<input v-model="date" type="date" :min="today" required @change="booking && readRoom()"></label>
          <label>开始时间<input v-model="time" type="time" step="300" required></label>
          <label>时长（分钟）<input v-model.number="duration" type="number" min="5" max="1440" step="5" required></label>
          <label>使用人数<input v-model.number="people" type="number" min="1" required></label>
          <label class="room-projector"><input v-model="projector" type="checkbox"> 需要投影</label>
          <label v-if="booking" class="room-purpose">用途<textarea v-model="purpose" rows="2" maxlength="120" placeholder="例如，小组讨论" required></textarea></label>
        </fieldset>
        <button v-if="!uncertain" class="primary" type="submit" :disabled="loading || submitting"><Search v-if="!booking" :size="17"/> {{ booking ? '提交预约' : '查询教室' }}</button>
        <button v-else type="button" class="primary" :disabled="submitting" @click="checkSubmission">查询提交结果</button>
        <p v-if="error" class="room-error" role="alert">{{ error }}</p>
        <div v-if="alternatives.length" class="room-alternatives">
          <RouterLink v-for="room in alternatives" :key="room.id" :to="linkToRoom(room)">{{ room.name }} <ArrowUpRight :size="15"/></RouterLink>
        </div>
      </form>

      <section v-if="booking" class="paper room-day">
        <h2><DoorOpen :size="21"/> 开放时段</h2>
        <p v-if="loading" role="status">正在读取教室…</p>
        <template v-else-if="availability">
          <p>{{ availability.room.capacity }} 座<template v-if="availability.room.equipment.length"> · {{ availability.room.equipment.join('、') }}</template></p>
          <div v-if="freeSlots.length" class="room-slots">
            <span v-for="slot in freeSlots" :key="slot.start">{{ clock(slot.start) }}–{{ clock(slot.end) }}</span>
          </div>
          <p v-else>该日期暂无空闲时段。</p>
        </template>
      </section>
    </div>

    <template v-if="!booking">
      <p v-if="loading" class="paper campus-state" role="status">正在查找教室…</p>
      <section v-else-if="candidates">
        <p v-if="!candidates.length" class="paper campus-state">此时段没有符合条件的教室。可以调整时间、人数或投影要求后再查。</p>
        <template v-else>
          <div class="room-results-head">
            <h2>可预约教室</h2><span>{{ candidates.length }} 间</span>
            <span v-if="searched && searched.start !== undefined">{{ searched.date }} · {{ clock(searched.start) }}–{{ clock(searched.start + searched.duration) }}</span>
          </div>
          <ul class="room-results">
            <li v-for="item in candidates.slice(0, displayed)" :key="item.room.id" class="paper room-result">
              <div class="room-result-title"><span class="room-icon"><DoorOpen :size="22"/></span><h3>{{ item.room.name }}</h3></div>
              <p><MapPin :size="15"/> {{ item.room.location }}</p>
              <p><UsersRound :size="15"/> {{ item.room.capacity }} 座<template v-if="item.room.equipment.length"> · {{ item.room.equipment.join('、') }}</template></p>
              <RouterLink class="secondary" :to="linkToRoom(item.room)">预约这间 <ArrowUpRight :size="16"/></RouterLink>
            </li>
          </ul>
          <button v-if="displayed < candidates.length" type="button" class="secondary room-more" @click="displayed += 12">加载更多教室</button>
        </template>
      </section>
    </template>
  </section>
</template>

<style scoped>
.rooms-workspace { margin-bottom: 18px; }
.rooms-with-detail { display: grid; grid-template-columns: minmax(0,1.4fr) minmax(0,1fr); gap: 14px; }
.room-filters, .room-day { padding: clamp(13px, 2vw, 23px); min-width: 0; }
.room-filters h2, .room-day h2, .room-result-title { display: flex; align-items: center; gap: 9px; margin-bottom: 12px; }
.room-filters fieldset { display: flex; align-items: end; flex-wrap: wrap; gap: 12px; padding: 0; margin: 0 0 13px; border: 0; min-width: 0; }
.room-filters label { display: grid; gap: 5px; min-width: 106px; font-size: 14px; font-weight: 650; }
.room-filters label input { max-width: 100%; min-height: 42px; }
.room-filters label:not(:first-child, .room-projector) input { max-width: 130px; }
.room-filters label.room-projector { display: flex; align-items: center; min-height: 42px; }
.room-filters .room-purpose { flex-basis: 100%; }
.room-filters .room-purpose textarea { resize: vertical; }
.room-filters .primary, .room-result .secondary, .room-confirmation a { display: inline-flex; align-items: center; gap: 6px; }
.room-slots { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 12px; }
.room-slots span { padding: 6px 10px; border-radius: 20px; color: #17604e; background: #e7f4ed; }
.room-error { margin-top: 9px; color: #992d21; }
.room-alternatives { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 8px; }
.room-alternatives a, .room-result p, .campus-page-head p { display: inline-flex; gap: 6px; align-items: center; }
.room-results-head { display: flex; align-items: baseline; flex-wrap: wrap; gap: 10px; margin: 0 0 10px; }
.room-results-head span { color: #466584; }
.room-results { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 12px; padding: 0; list-style: none; }
.room-result { display: flex; flex-direction: column; align-items: start; gap: 7px; min-width: 0; padding: 16px; }
.room-result p { color: #456382; }
.room-result p svg { flex: none; }
.room-result .secondary { align-self: end; margin-top: auto; }
.room-result-title { margin-bottom: 0; }
.room-result-title h3 { overflow-wrap: anywhere; }
.room-icon { display: grid; place-items: center; width: 38px; height: 38px; color: #1e5c95; background: #e1efff; border-radius: 10px; flex: none; }
.room-more { display: block; margin: 16px auto; }
.room-confirmation p { margin-bottom: 8px; }
@media (max-width: 860px) { .room-results { grid-template-columns: repeat(2,minmax(0,1fr)); } }
@media (max-width: 600px) {
  .room-results, .rooms-with-detail { grid-template-columns: minmax(0,1fr); }
  .room-filters fieldset { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); }
  .room-filters label { min-width: 0; }
  .room-filters .room-purpose { grid-column: 1 / -1; }
  .room-filters label input { width: 100%; max-width: 100%; }
  .room-filters .room-projector input { width: auto; }
}
</style>
