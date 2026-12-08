<script setup lang="ts">
import {computed,nextTick,onUnmounted,ref,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import QRCode from 'qrcode'
import { CalendarDays, CheckCircle2, ChevronRight, DoorOpen, MapPin, Search, Ticket } from 'lucide-vue-next'
import {identity,audit} from '../platform'
import {campus,rooms,BOOK_KEY,ROOMS_KEY,read,save,saveRooms} from '../services/campus'
import {bookings,bookingAction,bookingLabels,checkinEnd,inCheckinWindow,shortCode,simulateClock,overlaps,canManageRoom} from '../services/schedule'
import {TODAY,NOW,LAST_DAY,clock,dayLabel} from '../services/time'
import type {Availability,Receipt,Room} from '../services/types'
import { matchesRoom, roomBuilding, roomFloor } from '../services/roomInventory'
import RoomFilters from '../components/RoomFilters.vue'
import BookingStatus from '../components/BookingStatus.vue'
import RoomTag from '../components/RoomTag.vue'
import Ribbon from '../components/Ribbon.vue'
import {catalog} from './catalog'
import {store as teaching} from '../features/academic/academic'
import {read as readOperations} from '../features/operations/model'
const repairQueue=()=>readOperations().repairs.filter(r=>r.building===identity.value.scope && ['待受理','待派单','待确认'].includes(r.status))
const leaveQueue=computed(()=>teaching.value.leaves.filter(r=>r.approver===identity.value.id && ['待审批','待销假确认'].includes(r.status)))

const props=defineProps<{page:string}>()
const router=useRouter(), route=useRoute()
const date=ref(TODAY), people=ref(8), projector=ref(false)
const roomId=ref(rooms[0]?.id??'')
const all=ref<Availability[]>([]), list=ref<Receipt[]>([])
const filter=ref(''), code=ref(''), reason=ref(''), message=ref(''), failure=ref(false), busy=ref(false)
const qr=ref(''), CLOCK_KEY='cadence.resource.clock', minute=ref(Number(localStorage.getItem(CLOCK_KEY)??NOW))
const mine=computed(()=>list.value.filter(r=>(r.owner??'student-01')===identity.value.id))
const manageable=computed(()=>list.value.filter(r=>canManageRoom(r.roomId)))
const isResourceWorkbench = computed(() => props.page === 'A02' && ['operator', 'admin'].includes(identity.value.role))
const isBookingDesk = computed(() => props.page === 'A27' || isResourceWorkbench.value)
const row = computed(() => {
  const records = isBookingDesk.value ? manageable.value : mine.value
  const selectedId = String(route.query.id ?? '')
  if (selectedId) return records.find(record => record.id === selectedId)
  return isBookingDesk.value ? shown.value[0] : undefined
})
const reviewDetail = ref<HTMLElement>()
const result=computed(()=>manageable.value.find(r=>shortCode(r.id)===code.value.replace(/\s/g,'').replace(/^CADENCE:/,'')))
const ticketRoom=computed(()=>rooms.find(r=>r.id===row.value?.roomId))
const room=computed(()=>rooms.find(r=>r.id===roomId.value))
const ticketOK = computed(() => props.page === 'M25' && !!row.value && row.value.status === 'confirmed' && inCheckinWindow(row.value, minute.value))
const ticketNext = computed(() => {
  const current = row.value
  if (!current) return ''
  switch (current.status) {
    case 'pending': return '等待场地管理员审核。处理结果会发送到消息中心。'
    case 'confirmed':
      if (ticketOK.value) return '请在到场时向管理员出示以下二维码或短码。'
      if (current.date < TODAY || (current.date === TODAY && minute.value >= checkinEnd(current))) return '凭证已过可核销时段，请联系场地管理员。'
      return '请于 ' + format(current) + ' 到场。' + clock(current.start) + ' 起可出示核销码。'
    case 'in_use': return '请于 ' + clock(current.start + current.duration) + ' 前归还场地。'
    case 'completed': return '本次场地使用已完成。'
    case 'rejected': return '你可以查看处理说明，调整场地或时间后重新申请。'
    case 'cancelled': return '本次预约已取消。如仍需使用场地，可重新申请。'
    case 'no_show': return '已过到场核销时段。如需补录，请联系场地管理员。'
    case 'expired': return '审核超时，原时段已释放。你可以重新申请。'
  }
})
const resultCanCheckin = computed(() => !!result.value && result.value.status === 'confirmed' && inCheckinWindow(result.value, minute.value))
const roomFor = (r: Receipt) => rooms.find(room => room.id === r.roomId)
const pendingOnly = ref(isResourceWorkbench.value)
const pending=computed(()=>manageable.value.filter(r=>r.status==='pending'))
const shown = computed(() => manageable.value
  .filter(r => (!pendingOnly.value || r.status === 'pending') &&
    [r.id, r.roomId, roomFor(r)?.name ?? '', bookingLabels[r.status], r.purpose]
      .some(value => value.toLowerCase().includes(filter.value.trim().toLowerCase())))
  .sort((a, b) => Number(b.status === 'pending') - Number(a.status === 'pending') ||
    a.date.localeCompare(b.date) || a.start - b.start || a.id.localeCompare(b.id)))
watch(() => row.value?.id, () => { reason.value = '' })
const edit=ref<Room>()
const closureStart=ref('16:00'), closureEnd=ref('17:00')
const closeReason=ref('')
const managedRooms=computed(()=>rooms.filter(r=>canManageRoom(r.id)))
const locationScope=computed(()=>canManageRoom(roomId.value))
const building = ref('')
const floor = ref('')
const roomNumber = ref('')
const filterRooms = computed(() => ['A25', 'A26'].includes(props.page) ? managedRooms.value : rooms)
const filteredRooms = computed(() => filterRooms.value
  .filter(r => matchesRoom(r, building.value, floor.value, roomNumber.value) &&
    (props.page !== 'M22' || (r.enabled !== false && r.capacity >= people.value && (!projector.value || r.equipment.includes('投影'))))))
const pageSize = computed(() => props.page === 'M22' ? 6 : 19)
const roomPage = ref(1)
const pageCount = computed(() => Math.max(1, Math.ceil(filteredRooms.value.length / pageSize.value)))
const pageRooms = computed(() => filteredRooms.value.slice((roomPage.value - 1) * pageSize.value, roomPage.value * pageSize.value))
watch([building, floor, roomNumber, people, projector, date], () => { roomPage.value = 1 })
watch(pageCount, count => { if (roomPage.value > count) roomPage.value = count })
if (props.page === 'A26') {
  if (!canManageRoom(roomId.value)) roomId.value = managedRooms.value[0]?.id ?? ''
  if (room.value) {
    building.value = roomBuilding(room.value)
    floor.value = roomFloor(room.value)
  }
  watch(filteredRooms, values => {
    if (!values.some(item => item.id === roomId.value)) roomId.value = values[0]?.id ?? ''
  })
}
const availabilityRooms = computed(() => {
  if (props.page === 'M22') return pageRooms.value
  if (props.page === 'A26') return room.value ? [room.value] : []
  if (props.page === 'A02') return rooms.filter(r => r.enabled !== false &&
    (!['operator', 'admin'].includes(identity.value.role) || canManageRoom(r.id))).slice(0, 2)
  return []
})
const availabilityLoading = ref(false)
let refreshVersion = 0
async function refresh() {
  const version = ++refreshVersion
  list.value = bookings()
  const ids = availabilityRooms.value.map(r => r.id)
  if (!ids.length) { all.value = []; availabilityLoading.value = false; return }
  all.value = []
  availabilityLoading.value = true
  try {
    const result = await campus.getRoomAvailabilities(ids, date.value)
    if (version === refreshVersion) all.value = result
  } catch (e) {
    if (version === refreshVersion) { all.value = []; error(e) }
  } finally {
    if (version === refreshVersion) availabilityLoading.value = false
  }
}
watch([date, availabilityRooms], () => void refresh(), {immediate:true})
watch(() => ticketOK.value ? row.value?.id : undefined, async (id, _, onCleanup) => {
  qr.value = ''
  if (!id) return
  let current = true
  onCleanup(() => { current = false })
  try {
    const image = await QRCode.toDataURL('CADENCE:' + shortCode(id), { margin: 4, width: 200, errorCorrectionLevel: 'M' })
    if (current) qr.value = image
  } catch {
    // The short code remains available if QR rendering fails.
  }
}, { immediate: true })
function sync(e:StorageEvent){if(e.key===CLOCK_KEY)minute.value=Number(e.newValue??NOW);if(e.key===BOOK_KEY || e.key===ROOMS_KEY)void refresh()}
function refocus(){void refresh()}
window.addEventListener('storage',sync)
window.addEventListener('focus',refocus)
onUnmounted(()=>{window.removeEventListener('storage',sync);window.removeEventListener('focus',refocus)})
function error(e:unknown){failure.value=true;message.value=e instanceof Error?e.message:'操作失败，请重试。'}
function info(text:string){failure.value=false;message.value=text}
async function action(r:Receipt, key:Parameters<typeof bookingAction>[1]){
  if(busy.value)return
  if(['reject','cancel','manual'].includes(key)&&!reason.value.trim()){error(Error('请填写办理原因。'));return}
  busy.value=true
  try {
    const changed = await bookingAction(r.id,key,reason.value.trim(),minute.value)
    if (isBookingDesk.value && !route.query.id && row.value?.id === r.id) {
      await router.replace({path:route.path,query:{id:r.id}})
    }
    reason.value = ''
    await refresh()
    info(changed.id + ' · ' + bookingLabels[changed.status])
  }
  catch(e){error(e)}
  finally{busy.value=false}
}
async function open(r: Receipt) {
  await router.replace({path:route.path,query:{id:r.id}})
  reason.value = ''
  message.value = ''
  await nextTick()
  if (window.matchMedia('(max-width: 760px)').matches) reviewDetail.value?.focus()
}
function format(r:Receipt){return dayLabel(r.date)+' '+clock(r.start)+'–'+clock(r.start+r.duration)}
function parse(value:string){const [h,m]=value.split(':').map(Number);return (h??0)*60+(m??0)}
function recommend(availability: Availability) {
  const now = date.value === TODAY ? NOW : 0
  const segment = availability.segments.find(item => item.kind === 'free' && item.end - Math.max(item.start, now) >= 5)
  if (!segment) return
  const start = Math.max(segment.start, now)
  return {path:'/reservation', query:{room:availability.room.id, date:date.value, people:people.value,
    projector:projector.value ? '1' : '0', start, duration: Math.min(120, segment.end - start)}}
}
function startEdit(r?:Room){
  edit.value=r?{...r,equipment:[...r.equipment]}:{id:'',name:'',number:'',location:'第三教学楼 · 2层',capacity:12,equipment:['投影','白板'],enabled:true}
}
async function applyRoom(){
  const draft=edit.value
  if(!draft)return
  if(!draft.name.trim()||!draft.number.trim()||!Number.isInteger(draft.capacity)||draft.capacity<1){error(Error('请填写门牌、名称及容量。'));return}
  const existing=rooms.find(r=>r.id===draft.id)
  if(identity.value.role!=='admin' && ((existing && !canManageRoom(existing.id)) || draft.location.split(' · ')[0]!==identity.value.scope)){error(Error('场地超出当前管理范围。'));return}
  if(rooms.some(r=>r.id!==draft.id&&r.number===draft.number.trim()&&roomBuilding(r)===roomBuilding(draft))){error(Error('此楼层已有同一房间编号。'));return}
  if(existing && draft.enabled===false && list.value.some(r=>r.roomId===draft.id&&['pending','confirmed','in_use'].includes(r.status))){error(Error('此场地仍有有效预约，请先办理后再停用。'));return}
  if(existing)Object.assign(existing,draft)
  else rooms.push({...draft,id:'space-'+crypto.randomUUID()})
  saveRooms()
  if(!roomId.value)roomId.value=rooms[0]?.id??''
  audit('维护校园空间',draft.name);edit.value=undefined;await refresh();info('场地已保存。')
}
async function updateHours(){
  if(!room.value || !locationScope.value)return
  const form=document.querySelector<HTMLFormElement>('#open-rule')
  if(!form)return
  const values=new FormData(form)
  const start=parse(String(values.get('open'))), end=parse(String(values.get('close')))
  if(!Number.isFinite(start)||!Number.isFinite(end)||start%5||end%5||start>=end){error(Error('开放起止必须按 5 分钟对齐，且结束晚于开始。'));return}
  if(list.value.some(r=>r.roomId===roomId.value&&r.date>=TODAY&&['pending','confirmed','in_use'].includes(r.status)&&(r.start<start||r.start+r.duration>end))){error(Error('规则影响已有预约，请先办理相关预约。'));return}
  room.value.open=start;room.value.close=end
  saveRooms()
  audit('修改开放时间',room.value.name);await refresh();info('开放时间已更新。')
}
async function toggleClosure(remove=false) {
  if(!locationScope.value)return
  const slot={roomId:roomId.value,date:date.value,start:parse(closureStart.value),end:parse(closureEnd.value)}
  if(!Number.isFinite(slot.start)||!Number.isFinite(slot.end)||slot.start%5||slot.end%5||slot.start>=slot.end){error(Error('请选择有效的五分钟区间。'));return}
  try {
    await navigator.locks.request(BOOK_KEY,()=>{
      const db=read()
      if(remove) db.closures=(db.closures??[]).filter(s=>!(overlaps(s,slot)&&s.start===slot.start&&s.end===slot.end))
      else{
        if(!closeReason.value.trim())throw Error('请填写停用原因。')
        if(campus.getBlocks(slot.roomId,slot.date,db).some(x=>x.start<slot.end&&slot.start<x.end))throw Error('选定区间已经存在占用，请调整时间。')
        db.closures=[...(db.closures??[]),slot]
      }
      save(db)
    })
    audit(remove?'撤销停用':'新增临时停用',room.value?.name+' '+date.value+' '+closeReason.value)
    await refresh();info(remove?'已撤销该停用区间。':'停用时段已生效。')
  }catch(e){error(e)}
}
async function advance(){
  if(!Number.isInteger(minute.value)||minute.value<0||minute.value>1439){error(Error('请输入 0–1439 之间的分钟数。'));return}
  localStorage.setItem(CLOCK_KEY,String(minute.value))
  await simulateClock(minute.value);await refresh();info('已按演示时刻刷新预约状态。')
}
async function copy(value:string) {
  try{await navigator.clipboard.writeText(value);info('业务编号已复制。')}catch{info(value)}
}
</script>

<template>
<div class="page-heading"><div><div class="kicker"><span class="accent-line"></span>校园空间</div><h1>{{catalog[page]?.title}}</h1></div><span class="soft-tag">{{dayLabel(date)}}</span></div>
<div v-if="message" class="feedback" :class="failure?'warn':'good'" :role="failure?'alert':'status'">{{message}}</div>
<div v-if="page==='M22'" class="panel-stack">
  <section class="paper admin-panel">
    <RoomFilters v-model:building="building" v-model:floor="floor" v-model:number="roomNumber" :rooms="filterRooms" with-number/>
    <div class="form-grid"><label>日期<input v-model="date" type="date" :min="TODAY" :max="LAST_DAY"></label><label>至少容纳<input v-model.number="people" type="number" min="1"></label><label class="check-line"><input v-model="projector" type="checkbox"> 需要投影</label></div>
    <p class="muted room-config-note">容量、设备和开放时段为演示配置。</p>
  </section>
  <section v-for="a in all" :key="a.room.id" class="paper admin-panel">
    <div class="section-head"><h2><DoorOpen/>{{a.room.name}}</h2><RouterLink v-if="recommend(a)" class="secondary" :to="recommend(a)!">查看并预约</RouterLink><span v-else class="soft-tag">当天无可预约时段</span></div><p class="meta"><MapPin :size="16"/>{{a.room.location}} · {{a.room.capacity}} 座 · {{a.room.equipment.join('、')}}</p><Ribbon :segments="a.segments" :today="date===TODAY"/>
  </section>
  <p v-if="availabilityLoading" role="status">正在查询场地…</p>
  <p v-else-if="!all.length">没有满足条件的场地。可调整楼栋、门牌、人数或设备筛选。</p>
</div>
<section v-else-if="page==='M24'" class="paper admin-panel">
  <div class="section-head"><h2>本人预约</h2><RouterLink class="primary" to="/p/M22">找场地</RouterLink></div>
  <ul v-if="mine.length" class="row-list"><li v-for="r in mine" :key="r.id"><div><strong>{{rooms.find(x=>x.id===r.roomId)?.name}}</strong><p>{{format(r)}} · {{r.id}}</p></div><BookingStatus :status="r.status"/><RouterLink :to="'/p/M25?id='+r.id">详情</RouterLink></li></ul>
  <p v-else>暂无预约记录。</p>
</section>
<template v-else-if="page==='M25'">
  <RouterLink class="back-link" to="/p/M24">← 我的预约</RouterLink>
  <section v-if="row" class="paper ticket campus-pass">
    <header class="pass-header">
      <div class="pass-label"><Ticket :size="17" aria-hidden="true"/>预约凭证</div>
      <BookingStatus :status="row.status"/>
      <div class="pass-room"><RoomTag v-if="ticketRoom" :room="ticketRoom"/><h2>{{ ticketRoom?.name ?? row.roomId }}</h2></div>
      <p>{{ ticketRoom?.location ?? row.roomId }}</p>
      <p class="pass-period"><span>{{ dayLabel(row.date) }}</span><strong>{{ clock(row.start) }}–{{ clock(row.start + row.duration) }}</strong></p>
    </header>
    <div class="pass-verification" :class="{ 'pass-checked': row.checkedAt !== undefined }">
      <template v-if="ticketOK">
        <img v-if="qr" :src="qr" alt="预约核销二维码" width="148" height="148">
        <div>
          <span>到场核销码</span>
          <strong class="pass-shortcode">{{ shortCode(row.id).replace(/(....)(....)/, '$1 $2') }}</strong>
          <p>有效至 {{ clock(checkinEnd(row)) }}</p>
        </div>
      </template>
      <template v-else-if="row.checkedAt !== undefined">
        <CheckCircle2 :size="28" aria-hidden="true"/>
        <div><strong>已到场 · {{ clock(row.checkedAt) }}</strong><p>{{ ticketNext }}</p></div>
      </template>
      <div v-else><strong>{{ bookingLabels[row.status] }}</strong><p>{{ ticketNext }}</p></div>
    </div>
    <details class="ticket-history pass-details">
      <summary>预约详情与业务编号</summary>
      <dl class="booking-facts">
        <dt>用途</dt><dd>{{ row.purpose }} · {{ row.people }} 人</dd>
        <dt>设备</dt><dd>{{ row.projector ? '需要投影' : '无设备要求' }}</dd>
        <dt>业务编号</dt><dd class="booking-reference">{{ row.id }} <button class="text-btn" @click="copy(row.id)">复制编号</button></dd>
      </dl>
    </details>
    <p v-if="row.reason" class="ticket-reason">处理说明：{{ row.reason }}</p>
    <details v-if="row.history?.length" class="ticket-history"><summary>办理记录</summary><ul><li v-for="(item,i) in row.history" :key="i">{{ item }}</li></ul></details>
    <details v-if="row.status==='confirmed'" class="ticket-history">
      <summary>演示时刻 {{ clock(minute) }}</summary>
      <label class="field">演示时刻（当天分钟数）<input type="number" v-model.number="minute" :min="NOW" :max="1439" step="5"></label>
    </details>
    <template v-if="['pending','confirmed'].includes(row.status)"><label class="field">取消原因<input v-model="reason"></label><button class="secondary" @click="action(row,'cancel')" :disabled="busy">取消预约</button></template>
  </section>
  <p v-else>找不到这条本人预约。</p>
</template>
<div v-else-if="page==='A02' && !isResourceWorkbench" class="home-grid">
  <section class="paper admin-panel"><div class="section-head"><h2><CalendarDays/>岗位事项</h2></div>
    <div class="action-row">
      <RouterLink v-if="identity.role==='counselor'" class="primary" to="/p/A18">请假审批</RouterLink>
      <RouterLink v-else-if="identity.role==='logistics'" class="primary" to="/p/A22">工单调度</RouterLink>
      <RouterLink v-else-if="identity.role==='academic'" class="primary" to="/p/A13">管理课表</RouterLink>
      <RouterLink v-else class="primary" to="/p/A27">管理预约与核销</RouterLink>
      <RouterLink class="secondary" to="/p/A36">业务统计</RouterLink>
    </div>
  </section>
  <section class="paper admin-panel" v-if="identity.role==='counselor'"><h2>班级待审事项</h2><ul class="row-list"><li v-for="r in leaveQueue" :key="r.id"><span>{{r.id}} · {{r.status}}</span><RouterLink :to="'/p/A19?id='+r.id">办理</RouterLink></li></ul><p v-if="!leaveQueue.length">暂无班级请假待办。</p></section>
  <section class="paper admin-panel" v-else-if="identity.role==='logistics'"><h2>属地待办工单</h2><ul class="row-list"><li v-for="r in repairQueue()" :key="r.id"><span>{{r.id}} · {{r.status}} · {{r.location}}</span><RouterLink :to="'/p/A23?id='+r.id">调度</RouterLink></li></ul><p v-if="!repairQueue().length">暂无属地工单。</p></section>
  <section class="paper admin-panel" v-else><div class="section-head"><h2>今日空间预览</h2><RouterLink v-if="managedRooms.length" class="secondary" to="/p/A26">查看开放日历</RouterLink></div><article v-for="a in all" :key="a.room.id"><h3>{{a.room.name}}</h3><Ribbon :segments="a.segments" today/></article></section>
</div>
<div v-else-if="page==='A06'||page==='A25'" class="panel-stack">
  <section class="paper admin-panel">
    <div class="section-head"><h2>{{page==='A06'?'校区空间台账':'可预约场地'}}</h2><button v-if="identity.role==='admin'||page==='A25'" class="primary" @click="startEdit()">新增场地</button></div>
    <RoomFilters v-model:building="building" v-model:floor="floor" v-model:number="roomNumber" :rooms="filterRooms" with-number/>
    <div class="data-table"><table><thead><tr><th>门牌</th><th>位置</th><th>容量</th><th>状态</th><th>操作</th></tr></thead><tbody><tr v-for="r in pageRooms" :key="r.id"><td>{{r.name}}</td><td>{{r.location}}</td><td>{{r.capacity}}</td><td>{{r.enabled===false?'停用':'开放'}}</td><td><button v-if="identity.role==='admin'||page==='A25'" class="secondary" @click="startEdit(r)">编辑</button><RouterLink v-else :to="'/p/'+(identity.role==='academic'?'A13':'A22')">相关业务</RouterLink></td></tr></tbody></table></div>
  </section>
  <form v-if="edit" class="paper admin-panel panel-stack" @submit.prevent="applyRoom"><h2>{{edit.id?'编辑场地':'新增场地'}}</h2><div class="form-grid"><label>名称<input v-model.trim="edit.name" required></label><label>房间号<input v-model.trim="edit.number" required></label><label>位置<input v-model.trim="edit.location" required></label><label>容量<input v-model.number="edit.capacity" required type="number" min="1"></label></div><label class="check-line"><input type="checkbox" value="投影" v-model="edit.equipment"> 配备投影</label><label class="check-line"><input type="checkbox" v-model="edit.enabled" :true-value="false" :false-value="true"> 停用场地</label><label class="check-line"><input type="checkbox" v-model="edit.autoApprove"> 自动确认预约</label><div class="action-row"><button class="primary">保存</button><button type="button" class="secondary" @click="edit=undefined">取消</button></div></form>
</div>
<div v-else-if="page==='A26'" class="panel-stack">
  <section class="paper admin-panel panel-stack"><RoomFilters v-model:building="building" v-model:floor="floor" :rooms="filterRooms"/><div class="form-grid"><label>场地<select v-model="roomId"><option v-for="r in filteredRooms" :key="r.id" :value="r.id">{{r.name}}</option></select></label><label>日期<input type="date" v-model="date"></label></div><Ribbon v-if="all.find(a=>a.room.id===roomId)" :segments="all.find(a=>a.room.id===roomId)!.segments"/></section>
  <form v-if="room&&locationScope" :key="roomId" id="open-rule" class="paper admin-panel panel-stack" @submit.prevent="updateHours"><h2>常规开放时间</h2><div class="form-grid"><label>开始<input name="open" type="time" :value="clock(room.open??480)" step="300" required></label><label>结束<input name="close" type="time" :value="clock(room.close??1260)" step="300" required></label></div><div><button class="primary">核对并保存</button></div></form>
  <form v-if="locationScope" class="paper admin-panel panel-stack" @submit.prevent="toggleClosure()"><h2>临时停用</h2><div class="form-grid"><label>开始<input v-model="closureStart" type="time" step="300" required></label><label>结束<input v-model="closureEnd" type="time" step="300" required></label><label>原因<input v-model.trim="closeReason" required></label></div><div class="action-row"><button class="primary">检查并停用</button><button type="button" class="secondary" @click="toggleClosure(true)">移除该停用区间</button></div></form>
</div>
<div v-else-if="isBookingDesk" class="review-workspace">
  <section class="paper admin-panel review-queue">
    <div class="section-head"><h2>预约队列</h2><span class="soft-tag">{{ pending.length }} 笔待审核</span></div>
    <div class="action-row booking-filters">
      <button class="secondary" :aria-pressed="pendingOnly" @click="pendingOnly=true">待审核</button>
      <button class="secondary" :aria-pressed="!pendingOnly" @click="pendingOnly=false">全部记录</button>
      <input v-model="filter" placeholder="编号、教室、状态、用途" aria-label="筛选预约">
    </div>
    <ul v-if="shown.length" class="review-records">
      <li v-for="record in shown" :key="record.id">
        <button type="button" class="review-record" :aria-pressed="row?.id === record.id" :disabled="busy" @click="open(record)">
          <span class="review-record-title"><strong>{{ roomFor(record)?.name ?? record.roomId }}</strong><BookingStatus :status="record.status"/></span>
          <span>{{ format(record) }} · {{ record.people }} 人</span>
          <small>{{ record.id }} · {{ record.purpose }}</small>
          <ChevronRight :size="15" aria-hidden="true"/>
        </button>
      </li>
    </ul>
    <p v-else class="muted">暂无匹配预约。</p>
  </section>
  <div class="panel-stack review-detail">
  <section v-if="row" ref="reviewDetail" class="paper admin-panel panel-stack" tabindex="-1">
    <div class="section-head">
      <div class="booking-room"><RoomTag v-if="ticketRoom" :room="ticketRoom"/><h2>{{ ticketRoom?.name ?? row.roomId }}</h2></div>
      <BookingStatus :status="row.status"/>
    </div>
    <dl class="booking-facts">
      <dt>业务编号</dt><dd class="booking-reference">{{ row.id }}</dd>
      <dt>使用时段</dt><dd>{{ format(row) }}</dd>
      <dt>用途</dt><dd>{{ row.purpose }} · {{ row.people }} 人 · {{ row.projector ? '需要投影' : '无设备要求' }}</dd>
      <template v-if="row.checkedAt !== undefined"><dt>核销时间</dt><dd>{{ clock(row.checkedAt) }}</dd></template>
    </dl>
    <p v-if="row.reason">处理说明：{{ row.reason }}</p>
    <div v-if="['pending', 'confirmed', 'no_show'].includes(row.status)">
      <label class="field">处理说明<input v-model="reason" placeholder="驳回、取消与人工核销需填写"></label>
      <div class="action-row">
        <button v-if="row.status==='pending'" class="primary" :disabled="busy" @click="action(row,'approve')">同意预约</button>
        <button v-if="row.status==='pending'" class="secondary" :disabled="busy" @click="action(row,'reject')">驳回</button>
        <button v-if="['pending','confirmed'].includes(row.status)" class="secondary" :disabled="busy" @click="action(row,'cancel')">取消预约</button>
        <button v-if="['confirmed','no_show'].includes(row.status)" class="secondary" :disabled="busy" @click="action(row,'manual')">人工核销</button>
      </div>
    </div>
    <details v-if="row.history?.length"><summary>办理记录</summary><ul><li v-for="(item,i) in row.history" :key="i">{{ item }}</li></ul></details>
  </section>
    <section v-else class="paper admin-panel"><h2>预约详情</h2><p class="muted">选中一笔预约即可查看详情和办理操作。</p></section>
  <section class="paper admin-panel panel-stack">
    <div class="section-head"><h2><Search/>核销台</h2></div>
    <div class="form-grid"><label>输入凭证码<input v-model.trim="code" placeholder="7294 1103" autocomplete="off"></label><label>演示时刻（当天分钟数）<input type="number" v-model.number="minute" min="0" max="1439" step="5"></label></div>
    <div v-if="result" class="action-row">
      <p>{{ result.id }} · {{ roomFor(result)?.name ?? result.roomId }} · {{ format(result) }}</p>
      <BookingStatus :status="result.status"/>
      <button v-if="resultCanCheckin" class="primary" :disabled="busy" @click="action(result,'checkin')">确认到场</button>
      <p v-else-if="result.checkedAt !== undefined" role="status">已核销 · {{ clock(result.checkedAt) }}</p>
      <p v-else-if="result.status === 'confirmed'" class="muted">有效时段 {{ dayLabel(result.date) }} {{ clock(result.start) }}–{{ clock(checkinEnd(result)) }}</p>
      <p v-else class="muted">此预约当前无法核销。</p>
    </div>
    <p v-else-if="code" class="muted">未找到匹配凭证。</p>
    <div><button class="secondary" @click="advance">刷新演示时钟与状态</button></div>
  </section>
    <div v-if="isResourceWorkbench" class="action-row">
      <RouterLink class="secondary" to="/p/A27">管理预约与核销</RouterLink>
      <RouterLink class="secondary" to="/p/A26">查看开放日历</RouterLink>
      <RouterLink class="secondary" to="/p/A36">业务统计</RouterLink>
    </div>
    <section v-if="isResourceWorkbench && all.length" class="paper admin-panel">
      <details><summary>今日空间预览</summary><article v-for="item in all" :key="item.room.id"><h3>{{ item.room.name }}</h3><Ribbon :segments="item.segments" today/></article></details>
    </section>
  </div>
</div>
<nav v-if="['M22','A06','A25'].includes(page) && filteredRooms.length" class="action-row room-pagination" aria-label="教室分页">
  <button type="button" class="secondary" :disabled="roomPage<=1" @click="roomPage--">上一页</button>
  <span role="status">共 {{ filteredRooms.length }} 间 · 第 {{ roomPage }} / {{ pageCount }} 页</span>
  <button type="button" class="secondary" :disabled="roomPage>=pageCount" @click="roomPage++">下一页</button>
</nav>
</template>
