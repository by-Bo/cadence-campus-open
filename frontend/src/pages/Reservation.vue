<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowRight, BookOpen, Bot, CalendarDays, Check, CheckCircle2, ChevronLeft, ChevronRight, CircleAlert, Clock, DoorOpen, Layers, Projector, Send, Users } from 'lucide-vue-next'
import { addDays, clock, dayLabel, isDate, LAST_DAY, monday, NOW, TODAY } from '../services/time'
import { identity } from '../platform'
import { campus, rooms } from '../services/campus'
import { buildingLabel, matchesRoom, roomBuilding, roomFloor } from '../services/roomInventory'
import RoomFilters from '../components/RoomFilters.vue'
import { INTENT_KEY, useDemo } from '../stores/demo'
import type { Availability, BookingInput, Conflict, Receipt, Room } from '../services/types'
import BookingStatus from '../components/BookingStatus.vue'
import Ribbon from '../components/Ribbon.vue'
interface Intent {key:string;input:BookingInput;owner?:string}
const route=useRoute(), demo=useDemo()
const classroomImage = import.meta.env.BASE_URL + 'images/classroom-illustration.webp'
const saved = JSON.parse(sessionStorage.getItem(INTENT_KEY) ?? 'null') as Intent | null
const prior = saved && (saved.owner ?? 'student-01') === identity.value.id ? saved : null
const initial=prior?.input
const roomId=ref(initial?.roomId??String(route.query.room??rooms[0]?.id??''))
if (!prior && !rooms.some(r => r.id === roomId.value && r.enabled !== false)) roomId.value = rooms.find(r => r.enabled !== false)?.id ?? ''
const seedDate=String(route.query.date??TODAY)
const dateValid = (value: string) => isDate(value) && value >= TODAY && value <= LAST_DAY
const date=ref(initial?.date??(dateValid(seedDate)?seedDate:TODAY))
const start=ref(initial?.start??Number(route.query.start??960)), duration=ref(initial?.duration??Number(route.query.duration??120))
const people=ref(initial?.people??Number(route.query.people??8)), projector=ref(initial?.projector??(route.query.projector!=='0'))
const purpose=ref(initial?.purpose??''), view=ref<'day'|'week'>('day'), anchor=ref(monday(date.value))
const day=ref<Availability>(), week=ref<Availability[]>([])
const floorAvailability = ref(new Map<string, Availability>())
const loading=ref(true), issue=ref(''), availabilityError=ref(''), busy=ref(false), unknown=ref(false)
const intent=ref<Intent|null>(prior), receipt=ref<Receipt>(), conflict=ref<Conflict>()
const room=computed(()=>rooms.find(r=>r.id===roomId.value))
const activeRooms = computed(() => rooms.filter(room => room.enabled !== false))
const buildingFilter = computed({
  get: () => room.value ? roomBuilding(room.value) : '',
  set: (building: string) => {
    const target = activeRooms.value.find(item => matchesRoom(item, building, floorFilter.value))
      ?? activeRooms.value.find(item => matchesRoom(item, building, ''))
    if (target) roomId.value = target.id
  },
})
const floorFilter = computed({
  get: () => room.value ? roomFloor(room.value) : '',
  set: (floor: string) => {
    const target = activeRooms.value.find(item => matchesRoom(item, buildingFilter.value, floor))
    if (target) roomId.value = target.id
  },
})
const filteredRooms = computed(() => activeRooms.value.filter(item => matchesRoom(item, buildingFilter.value, floorFilter.value)))
const roomGroups = computed(() => {
  const floor = Number(floorFilter.value)
  const sorted = [...filteredRooms.value].sort((a, b) => a.number.localeCompare(b.number, 'zh-CN', { numeric: true }))
  if (!floor) return [{ label: '教室门牌', rooms: sorted }]
  const first = floor * 100
  const inRange = (item: Room, from: number, to: number) =>
    /^\d+$/.test(item.number) && Number(item.number) >= from && Number(item.number) <= to
  return [
    { label: (first + 1) + '–' + (first + 10), rooms: sorted.filter(item => inRange(item, first + 1, first + 10)) },
    { label: (first + 11) + '–' + (first + 19), rooms: sorted.filter(item => inRange(item, first + 11, first + 19)) },
    { label: '其他门牌', rooms: sorted.filter(item => !inRange(item, first + 1, first + 19)) },
  ].filter(group => group.rooms.length)
})
const startOptions=computed(()=>Array.from({length:Math.max(0,Math.floor(((room.value?.close??1260)-(room.value?.open??480))/5))},(_,i)=>(room.value?.open??480)+i*5).filter(n=>date.value!==TODAY || n>=NOW))
const weekDays=computed(()=>Array.from({length:7},(_,i)=>addDays(anchor.value,i)))
const submittedFeedback = ref<HTMLElement>()
const slotHeading = ref<HTMLElement>()
const purposeField = ref<HTMLTextAreaElement>()
const attempted = ref(false)
const availabilityFits = (value?: Availability) => value?.segments.some(s =>
  s.kind === 'free' && s.start <= start.value && start.value + duration.value <= s.end
)
const validPeople = computed(() => Number.isInteger(people.value) && people.value >= 1)
const peopleError = computed(() => {
  if (!validPeople.value) return '请输入至少 1 人的整数。'
  if (room.value && people.value > room.value.capacity) return '此教室仅有 ' + room.value.capacity + ' 座，超出 ' + (people.value - room.value.capacity) + ' 人。'
  return ''
})
const equipmentError = computed(() => projector.value && room.value && !room.value.equipment.includes('投影') ? '此教室没有投影设备。' : '')
const validTime = computed(() => dateValid(date.value) && Number.isInteger(start.value) &&
  start.value % 5 === 0 && start.value >= (date.value === TODAY ? NOW : 0) &&
  Number.isInteger(duration.value) && duration.value >= 5 && duration.value % 5 === 0 &&
  start.value + duration.value <= 1440)
const fits = computed(() => validTime.value && startOptions.value.includes(start.value) && availabilityFits(day.value))
const timeText = computed(() => validTime.value ? clock(start.value) + '–' + clock(start.value + duration.value) : '请选择时间')
const roomStatuses = computed(() => new Map(filteredRooms.value.map(item => {
  if (!validTime.value || !validPeople.value || loading.value || availabilityError.value) return [item.id, 'unknown'] as const
  if (item.capacity < people.value || (projector.value && !item.equipment.includes('投影'))) return [item.id, 'ineligible'] as const
  const availability = floorAvailability.value.get(item.id)
  if (!availability) return [item.id, 'unknown'] as const
  return [item.id, availabilityFits(availability) ? 'available' : 'conflict'] as const
})))
const roomStatusLabels = { available: '连续可约', conflict: '时段不可约', ineligible: '人数或设备不符', unknown: '待查询' }
const availableRoomCount = computed(() => [...roomStatuses.value.values()].filter(status => status === 'available').length)
const selectedBuilding = computed(() => room.value ? buildingLabel(roomBuilding(room.value)) : '')
const alternatives = computed(() => {
  if (loading.value || !day.value || !validTime.value || !validPeople.value || (!peopleError.value && !equipmentError.value)) return []
  return campus.findAlternatives({ roomId: roomId.value, date: date.value, start: start.value, duration: duration.value, people: people.value, projector: projector.value })
})
const canSend = computed(() => Boolean(room.value && room.value.enabled !== false && fits.value && purpose.value.trim() && !peopleError.value && !equipmentError.value))
let request=0
async function refresh() {
  const version=++request
  const selectedRoom=roomId.value, selectedDate=date.value
  availabilityError.value='';loading.value=true
  if (!selectedRoom) { day.value = undefined; loading.value = false; availabilityError.value = '当前没有开放的场地。'; return }
  if(!dateValid(selectedDate)){day.value=undefined;loading.value=false;availabilityError.value='请选择有效的预约日期。';return}
  try{
    const [floorRows, overview] = await Promise.all([
      campus.getRoomAvailabilities(filteredRooms.value.map(item => item.id), selectedDate),
      view.value==='week'?Promise.all(weekDays.value.filter(d=>d>=TODAY&&d<=LAST_DAY).map(d=>campus.getAvailability(selectedRoom,d))):Promise.resolve([]),
    ])
    if(version!==request)return
    floorAvailability.value = new Map(floorRows.map(row => [row.room.id, row]))
    day.value=floorAvailability.value.get(selectedRoom);week.value=overview
  } catch(e) {
    if(version!==request)return
    day.value=undefined
    availabilityError.value=e instanceof Error?e.message:'场地查询失败，请重试。'
  } finally { if(version===request) loading.value=false }
}
watch([roomId,date,view,anchor,()=>filteredRooms.value.map(item=>item.id).join(',')],()=>void refresh(),{immediate:true})
watch([roomId,date,start,duration,people,projector,purpose],()=>{
  if(unknown.value)return
  receipt.value=undefined;issue.value='';conflict.value=undefined
})
function pickDay(value:string){date.value=value;anchor.value=monday(value);view.value='day'}
function openDatePicker(event: MouseEvent) {
  const input = event.currentTarget as HTMLInputElement
  try { input.showPicker?.() } catch { /* The native field remains keyboard-editable. */ }
}
function pickStart(value:number){start.value=date.value===TODAY?Math.max(value,NOW):value}
function changeStart(delta:number) {
  if (!startOptions.value.length) return
  start.value = Math.max(startOptions.value[0]!, Math.min(startOptions.value.at(-1)!, Number(start.value || 0) + delta))
}
function useAlternative(room: Room) { roomId.value = room.id; conflict.value = undefined }
function changeLength(delta:number){duration.value=Math.max(5,Math.min(780, Number(duration.value||0)+delta))}
function changePeople(delta:number){people.value=Math.max(1,Math.floor(Number(people.value)||1)+delta)}
async function send(recover=false){
  if(busy.value || (!recover && loading.value)) return
  if (!recover && !canSend.value) {
    attempted.value = true
    if (peopleError.value) document.getElementById('booking-people')?.focus()
    else if (equipmentError.value) document.getElementById('booking-projector')?.focus()
    else if (!dateValid(date.value)) document.getElementById('reservation-date')?.focus()
    else if (!fits.value) slotHeading.value?.focus()
    else if (!purpose.value.trim()) purposeField.value?.focus()
    return
  }
  const input:BookingInput={roomId:roomId.value,date:date.value,start:start.value,duration:duration.value,people:people.value,projector:projector.value,purpose:purpose.value.trim()}
  if(recover && !intent.value)return
  if(!recover && JSON.stringify(intent.value?.input)!==JSON.stringify(input)) intent.value={key:crypto.randomUUID(),input,owner:identity.value.id}
  if(!intent.value)return
  busy.value=true
  issue.value=''; conflict.value=undefined
  sessionStorage.setItem(INTENT_KEY,JSON.stringify(intent.value))
  try{
    const result=await campus.submitReservation(intent.value.input,intent.value.key)
    unknown.value=result.kind==='unknown'
    if(result.kind==='conflict') conflict.value=result
    if(result.kind==='success') { receipt.value=result.receipt; attempted.value=false }
    if(!unknown.value) sessionStorage.removeItem(INTENT_KEY)
    if(!unknown.value) await refresh()
  } catch(e){issue.value=e instanceof Error?e.message:'提交失败。'; if(!unknown.value)sessionStorage.removeItem(INTENT_KEY)}
  finally {
    busy.value = false
    await nextTick()
    submittedFeedback.value?.focus()
  }
}
if(prior) unknown.value=true
const weekFree=(value:string)=>week.value.find(w=>w.date===value)?.segments.some(s=>s.kind==='free'&&s.end-Math.max(s.start,value===TODAY?NOW:0)>=duration.value)
</script>

<template>
<header class="page-heading reservation-heading">
  <div class="reservation-title">
    <div class="kicker"><span class="accent-line"></span>校园空间 <span class="english-kicker">ROOM BOOKING</span></div>
    <h1>场地预约</h1>
    <p>选择教室与连续使用时段，高效规划你的学习与协作</p>
  </div>
  <div class="reservation-heading-actions">
    <div class="reservation-links"><RouterLink to="/p/M22">场地查询</RouterLink><RouterLink to="/p/M24">我的预约 <ArrowRight :size="15" aria-hidden="true"/></RouterLink></div>
    <fieldset class="reservation-date" :disabled="unknown||busy">
      <legend class="sr-only">预约日期</legend>
      <button class="icon-btn" type="button" aria-label="前一天" :disabled="!dateValid(date)||date<=TODAY" @click="pickDay(addDays(date,-1))"><ChevronLeft :size="20"/></button>
      <label class="reservation-date-label"><CalendarDays :size="17" aria-hidden="true"/><span class="sr-only">预约日期</span><time :datetime="dateValid(date) ? date : undefined">{{ dayLabel(date) }}</time><input id="reservation-date" v-model="date" type="date" aria-label="预约日期" :min="TODAY" :max="LAST_DAY" required @click="openDatePicker" @change="dateValid(date)&&pickDay(date)"></label>
      <button class="icon-btn" type="button" aria-label="后一天" :disabled="!dateValid(date)||date>=LAST_DAY" @click="pickDay(addDays(date,1))"><ChevronRight :size="20"/></button>
    </fieldset>
  </div>
</header>
<form class="booking-layout" novalidate @submit.prevent="send()">
  <div class="left-column">
    <section class="paper booking-panel room-panel">
      <div class="section-head reservation-section-head">
        <h2><Layers aria-hidden="true"/>选择教室</h2>
        <span class="floor-availability" role="status"><Clock :size="16" aria-hidden="true"/>{{ timeText }}<span v-if="!loading && !availabilityError && validTime && validPeople"> · 连续可约 <b>{{ availableRoomCount }}</b> 间</span><span v-else-if="loading"> · 查询中</span></span>
      </div>
      <fieldset class="room-selection" :disabled="unknown||busy"><legend class="sr-only">教室</legend>
        <RoomFilters v-if="activeRooms.length" v-model:building="buildingFilter" v-model:floor="floorFilter" :rooms="activeRooms" required-location/>
        <div v-if="filteredRooms.length" class="door-board">
          <div class="door-board-title sr-only">
            <strong>{{ buildingLabel(buildingFilter) }}<template v-if="floorFilter"> · {{ floorFilter }} 层</template></strong>
            <span>{{ filteredRooms.length }} 间教室</span>
          </div>
          <div v-for="group in roomGroups" :key="group.label" class="door-group" role="group" :aria-label="group.label">
            <span class="door-range" aria-hidden="true">{{ group.label }}</span>
            <div class="door-grid">
              <label v-for="item in group.rooms" :key="item.id" class="door-option" :data-availability="roomStatuses.get(item.id)" :title="item.name + ' · ' + roomStatusLabels[roomStatuses.get(item.id) ?? 'unknown']">
                <input v-model="roomId" type="radio" name="room" :value="item.id" :aria-label="item.name" :aria-describedby="'room-status-' + item.id" class="sr-only">
                <span>{{ item.number }}<i aria-hidden="true"></i><Check :size="13" aria-hidden="true"/></span>
                <small :id="'room-status-' + item.id" class="sr-only">{{roomStatusLabels[roomStatuses.get(item.id) ?? 'unknown']}}</small>
              </label>
            </div>
          </div>
        </div>
      </fieldset>
      <div class="door-board-footer">
        <div class="door-legend"><span><i class="available"></i>连续可约</span><span><i class="conflict"></i>时段不可约</span><span v-if="[...roomStatuses.values()].includes('ineligible')"><i class="ineligible"></i>条件不符</span></div>
        <span v-if="room" class="selected-door">{{ selectedBuilding }} · {{ floorFilter }} 层 · {{ room.number }}</span>
      </div>
      <div v-if="room" class="door-details">
        <div class="door-details-rule">
          <span>{{ clock(room.open ?? 480) }}–{{ clock(room.close ?? 1260) }} · {{ room.autoApprove ? '自动确认' : '提交后审核' }}</span>
          <button type="button" class="door-time-link" @click="slotHeading?.focus()">查看可用时段 <ArrowRight :size="13" aria-hidden="true"/></button>
        </div>
      </div>
    </section>
    <section class="paper booking-panel slot-panel">
      <div class="section-head reservation-section-head">
        <h2 ref="slotHeading" tabindex="-1"><Clock aria-hidden="true"/>开放时段</h2>
        <div class="seg-toggle" aria-label="视图"><button type="button" :aria-pressed="view==='day'" @click="view='day'"><CalendarDays :size="16" aria-hidden="true"/>日视图</button><button type="button" :aria-pressed="view==='week'" @click="view='week'">周视图</button></div>
      </div>
      <fieldset v-if="view==='week'" class="date-fields" :disabled="unknown||busy"><legend class="sr-only">预约日期周视图</legend>
        <div class="daypick"><button class="icon-btn" type="button" aria-label="上一周" :disabled="anchor<=monday(TODAY)" @click="anchor=addDays(anchor,-7)"><ChevronLeft :size="18"/></button><strong>{{dayLabel(anchor,{month:'numeric',day:'numeric'})}}–{{dayLabel(weekDays[6]!,{month:'numeric',day:'numeric'})}}</strong><button class="icon-btn" type="button" aria-label="下一周" :disabled="anchor>=monday(LAST_DAY)" @click="anchor=addDays(anchor,7)"><ChevronRight :size="18"/></button></div>
        <div class="weekgrid"><button v-for="d in weekDays" :key="d" type="button" :aria-pressed="d===date" :disabled="d<TODAY||d>LAST_DAY" @click="pickDay(d)"><strong>{{dayLabel(d,{weekday:'short'})}}</strong><span>{{d.slice(8)}}</span><small>{{d<TODAY||d>LAST_DAY?'不可约':loading?'查询中':availabilityError?'未知':weekFree(d)?'有空闲':'无连续时段'}}</small></button></div>
      </fieldset>
      <p v-if="loading" role="status">正在查询时段…</p>
      <div v-else-if="availabilityError" class="feedback warn" role="alert">{{availabilityError}} <button type="button" class="text-btn" @click="refresh">重新查询</button></div>
      <Ribbon v-else-if="view==='day'&&day" :segments="day.segments" :today="date===TODAY" :start="start" :end="start+duration" :disabled="unknown||busy" @pick="value=>{if(!unknown&&!busy)pickStart(value)}"/>
      <div class="slot-time-choice">
        <div class="slot-time-readout"><CalendarDays :size="22" aria-hidden="true"/><strong>{{ timeText }}</strong><span>连续 {{ duration || 0 }} 分钟</span></div>
        <div class="action-row quick-times"><button v-for="n in [30,60,120]" :key="n" type="button" class="secondary" :aria-pressed="duration===n" :disabled="unknown||busy" @click="duration=n">{{n}} 分钟</button></div>
      </div>
      <fieldset class="time-fields" :disabled="unknown||busy"><legend class="sr-only">选择起止时段</legend>
        <div><label for="start-time">开始时间</label><div class="stepper start-stepper"><button type="button" aria-label="提前 5 分钟" :disabled="!startOptions.length||start<=startOptions[0]!" @click="changeStart(-5)">−</button><select id="start-time" aria-label="开始时间" v-model.number="start"><option v-for="n in startOptions" :key="n" :value="n">{{clock(n)}}</option></select><button type="button" aria-label="延后 5 分钟" :disabled="!startOptions.length||start>=startOptions.at(-1)!" @click="changeStart(5)">+</button></div></div>
        <div><label for="duration">连续时长（分钟）</label><div class="stepper"><button type="button" aria-label="减少 5 分钟" :disabled="duration<=5" @click="changeLength(-5)">−</button><input id="duration" v-model.number="duration" type="number" min="5" max="780" step="5" required><button type="button" aria-label="增加 5 分钟" :disabled="duration>=780" @click="changeLength(5)">+</button></div></div>
      </fieldset>
      <p v-if="!loading && !availabilityError && !receipt && !unknown" class="slot-selection-status" :class="{ 'slot-selection-free': fits }" role="status">
        <CheckCircle2 v-if="fits" :size="16" aria-hidden="true"/><CircleAlert v-else :size="16" aria-hidden="true"/>
        {{ fits ? timeText + ' 可连续预约' : '该时段不可连续预约，请调整开始时间或时长。' }}
      </p>
    </section>
    <nav class="reservation-shortcuts" aria-label="相关服务">
      <RouterLink to="/p/M24"><CalendarDays aria-hidden="true"/><span><strong>我的预约</strong><small>查看与管理预约</small></span><ChevronRight :size="16" aria-hidden="true"/></RouterLink>
      <RouterLink to="/p/M22"><DoorOpen aria-hidden="true"/><span><strong>场地查询</strong><small>浏览开放教室</small></span><ChevronRight :size="16" aria-hidden="true"/></RouterLink>
      <RouterLink to="/p/M37"><Bot aria-hidden="true"/><span><strong>智能助手</strong><small>按条件查找空间</small></span><ChevronRight :size="16" aria-hidden="true"/></RouterLink>
      <RouterLink to="/p/M07"><BookOpen aria-hidden="true"/><span><strong>办事指南</strong><small>了解预约流程</small></span><ChevronRight :size="16" aria-hidden="true"/></RouterLink>
    </nav>
  </div>
  <aside id="booking-summary" class="right-column">
    <section class="paper booking-panel summary-panel">
      <div class="summary-cover">
        <img :src="classroomImage" alt="" width="740" height="400">
        <div class="summary-cover-content">
          <div class="summary-cover-heading"><h2><CalendarDays :size="20" aria-hidden="true"/>核对预约</h2><span v-if="room" class="summary-approval">{{ room.autoApprove ? '自动确认' : '需审核' }}</span></div>
          <div v-if="room" class="summary-cover-room"><span>{{ selectedBuilding }}</span><strong>{{ room.number }}</strong></div>
          <div v-else class="summary-cover-room"><span>请选择教室</span></div>
          <p v-if="room" class="summary-cover-loc">{{ room.location }} · {{ room.capacity }} 座<span v-if="room.equipment.length"> · {{ room.equipment.join('、') }}</span></p>
          <small class="summary-image-label">教室示意</small>
        </div>
      </div>
      <div class="summary-cover-time">
        <div><span><CalendarDays :size="17" aria-hidden="true"/>日期</span><time :datetime="dateValid(date) ? date : undefined">{{ dayLabel(date) }}</time></div>
        <div><span><Clock :size="17" aria-hidden="true"/>预约时段</span><b>{{ timeText }}</b></div>
      </div>
      <div class="ticket-perforation" aria-hidden="true"></div>
      <fieldset class="booking-details" :disabled="unknown||busy"><legend class="sr-only">使用情况</legend>
        <div class="booking-people-field">
          <label for="booking-people"><Users :size="16"/> 使用人数</label>
          <div class="stepper people-stepper"><button type="button" aria-label="减少使用人数" :disabled="people<=1" @click="changePeople(-1)">−</button><input id="booking-people" v-model.number="people" type="number" min="1" :max="room?.capacity" :aria-invalid="!!peopleError" :aria-describedby="peopleError ? 'booking-people-error' : undefined" required><button type="button" aria-label="增加使用人数" @click="changePeople(1)">+</button></div>
          <p v-if="peopleError" id="booking-people-error" class="warn-text" role="status">{{ peopleError }}</p>
        </div>
        <label class="check-line booking-projector"><input id="booking-projector" v-model="projector" type="checkbox" :aria-describedby="equipmentError ? 'booking-equipment-error' : undefined"><Projector :size="16"/>需要投影</label>
        <p v-if="equipmentError" id="booking-equipment-error" class="warn-text" role="status">{{ equipmentError }}</p>
        <div v-if="(peopleError || equipmentError) && alternatives.length" class="action-row">
          <button v-for="item in alternatives" :key="item.id" type="button" class="secondary" @click="useAlternative(item)">改订 {{ item.name }} · {{ item.capacity }} 座</button>
        </div>
        <div class="booking-purpose">
          <label for="purpose">预约用途</label>
          <div class="purpose-entry"><textarea id="purpose" ref="purposeField" v-model="purpose" rows="2" maxlength="100" required placeholder="例如课程设计小组讨论" :aria-invalid="attempted && !purpose.trim()" :aria-describedby="attempted && !purpose.trim() ? 'purpose-error' : undefined"></textarea><span>{{ purpose.length }} / 100</span></div>
          <p v-if="attempted && !purpose.trim()" id="purpose-error" class="warn-text" role="alert">请填写预约用途。</p>
        </div>
      </fieldset>
      <div v-if="receipt" ref="submittedFeedback" class="feedback good" role="status" tabindex="-1"><CheckCircle2 :size="18"/><div><strong>预约已提交</strong> <BookingStatus :status="receipt.status"/><p>业务编号 <b>{{receipt.id}}</b></p><RouterLink :to="'/p/M25?id='+receipt.id">查看预约详情</RouterLink></div></div>
      <div v-if="conflict" ref="submittedFeedback" class="feedback warn" role="alert" tabindex="-1"><CircleAlert :size="18"/><div><strong>时段已被占用</strong><p>{{room?.name}} 的 {{clock(conflict.start)}}–{{clock(conflict.end)}} 已有占用，已保留预约条件。</p><button v-for="alt in conflict.alternatives" :key="alt.id" type="button" class="secondary" @click="useAlternative(alt)">改订 {{alt.name}}</button><p v-if="!conflict.alternatives.length">请选择其他时间。</p></div></div>
      <div v-if="unknown" ref="submittedFeedback" class="feedback warn" role="alert" tabindex="-1"><CircleAlert :size="18"/><div><strong>提交响应超时</strong><p>保留本次确认内容，原样重试可以核对预约结果。</p></div></div>
      <p v-if="issue" class="feedback warn" role="alert">{{issue}}</p>
      <div v-if="!receipt" class="booking-submit">
        <div class="booking-submit-summary"><strong>{{ room?.name || '未选择教室' }}</strong><small>{{ dayLabel(date, { month: 'numeric', day: 'numeric' }) }} · {{ timeText }}</small></div>
        <button v-if="unknown" type="button" class="primary wide" :disabled="busy" @click="send(true)">{{busy?'正在核对…':'原样重试'}}</button>
        <button v-else type="submit" class="primary wide" :disabled="busy||loading"><Send :size="18" aria-hidden="true"/> {{busy?'正在提交…':'确认提交预约'}} <ArrowRight :size="18" aria-hidden="true"/></button>
      </div>
      <p v-if="room" class="muted demo-caption"><CircleAlert :size="15" aria-hidden="true"/> {{ room.autoApprove ? '符合条件后自动确认预约' : '提交后由资源管理员审核' }}<span v-if="demo.mode!=='normal'" class="demo-status">{{ demo.mode==='timeout' ? '超时演示' : '冲突演示' }}</span></p>
      <p v-if="room?.description" class="summary-room-note">{{ room.description }}</p>
    </section>
  </aside>
</form>
</template>
