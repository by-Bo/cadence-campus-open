<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate, useRoute, useRouter } from 'vue-router'
import { audit, identity, notify } from '../../platform'
import Photos from './Photos.vue'
import { activeBookings, available, buildings, categories, departments, eventTypes, feedbackTypes, formatDate, isOverdue, itemTypes, key, localDate, makeId, read, repairStates, stamp, suggestions, workerName, workers } from './model'
import type { Claim, Event, Lost, Photo, RecordBase, Repair, State } from './model'

const props = defineProps<{page:string}>()
const route = useRoute()
const router = useRouter()
const state = ref(read())
const actor = computed(() => identity.value)
const admin = computed(() => actor.value.role === 'admin')
const dispatch = computed(() => admin.value || actor.value.role === 'logistics')
const operate = computed(() => admin.value || actor.value.role === 'operator')
const technician = computed(() => actor.value.role === 'technician')
const canHandleFeedback = computed(() => operate.value || ['logistics','academic'].includes(actor.value.role))
const id = computed(() => typeof route.query.id === 'string' ? route.query.id : '')
const path = (page:string, recordId?:string) => '/p/'+page+(recordId ? '?id='+encodeURIComponent(recordId) : '')
const go = (page:string, recordId?:string) => router.push(path(page, recordId))
const status = ref('')
const place = ref('')
const category = ref('')
const person = ref('')
const search = ref('')
const date = ref('')
const error = ref('')
const notice = ref('')
const note = ref('')
const pending = ref(0)
const rating = ref(5)
const worker = ref(workers[0]!.id)
const department = ref(departments[0]!.id)
const uploads = ref<Photo[]>([])
const proof = ref<Photo[]>([])
const form = ref(freshForm())
function freshForm() {
  return {building:buildings[0]!, location:'', description:'', category:'', contact:'', title:'', type:'招领', date:localDate().slice(0,10),
    start:'', end:'', deadline:'', capacity:20, condition:'', clue:'', method:'', hours:24, automatic:true}
}
const formVersion = ref(0)
const repair = computed(() => state.value.repairs.find(row => row.id === id.value && (dispatch.value && props.page==='A23' || props.page==='M20' && (row.owner===actor.value.id || technician.value && row.worker===actor.value.id))))
const now = ref(Date.now())
const event = computed(() => state.value.events.find(row => row.id===id.value))
const lost = computed(() => state.value.lost.find(row => row.id===id.value))
const repairs = computed(() => state.value.repairs.filter(row => {
  if (props.page==='A22' && !dispatch.value || props.page==='M21' && (!technician.value || row.worker!==actor.value.id) || props.page==='M19' && row.owner!==actor.value.id) return false
  if (place.value && row.building!==place.value || category.value && row.category!==category.value || person.value && row.worker!==person.value) return false
  if (status.value==='超时') return isOverdue(row,now.value)
  if (status.value==='退回调度') return row.status==='待派单' && row.history.at(-1)?.action==='退回调度'
  if (status.value==='临近超时') return row.dueAt>now.value && row.dueAt<now.value+4*3600000 && ['待接单','处理中'].includes(row.status)
  return !status.value || row.status===status.value
}).sort((a,b) => Number(b.status==='待接单')-Number(a.status==='待接单')))
const booking = computed(() => event.value?.bookings.find(row=>row.owner===actor.value.id))
const events = computed(() => state.value.events.filter(row => {
  if (props.page==='M28') return row.bookings.some(entry=>entry.owner===actor.value.id)
  if (props.page==='M26' && row.status!=='已发布') return false
  return (!status.value || row.status===status.value) && (!category.value || row.type===category.value) &&
    (!place.value || row.building===place.value) && (!date.value || row.start.startsWith(date.value))
}))
const lostRows = computed(() => state.value.lost.filter(row => {
  if (props.page==='M32') return row.owner===actor.value.id || row.claims.some(claim=>claim.owner===actor.value.id)
  if (props.page==='M29' && row.status!=='已发布') return false
  return (!status.value || (props.page==='M29'?row.type:row.status)===status.value) && (!category.value || row.category===category.value) &&
    (!place.value || row.building===place.value) && (!date.value || row.date===date.value) &&
    (!search.value || (row.title+' '+row.description).includes(search.value.trim()))
}))
const feedbackRows = computed(() => state.value.feedback.filter(row => props.page==='A33'
  ? (operate.value || row.assignee===actor.value.role) && (!status.value || status.value===row.status)
  : row.owner===actor.value.id))
const lostVisible = computed(() => !!lost.value && (lost.value.status==='已发布' || lost.value.owner===actor.value.id || lost.value.claims.some(row=>row.owner===actor.value.id)))
const claims = computed(() => lost.value?.claims.filter(claim => claim.owner===actor.value.id || lost.value?.owner===actor.value.id) ?? [])
const expanded = ref('')
const ruleId = ref('')
const claimSelected = ref('')
const hidden = computed(() => {
  if (['A22','A23','A24'].includes(props.page)) return !dispatch.value
  if (['A28','A29','A30','A31','A32'].includes(props.page)) return !operate.value
  if (props.page==='A33') return !canHandleFeedback.value
  if (props.page==='M21') return !technician.value
  return false
})
function reset() {
  status.value=''; place.value=''; category.value=''; person.value=''; search.value=''; date.value=''
  error.value=''; notice.value=''; note.value=''; pending.value=0; uploads.value=[]; proof.value=[]
  expanded.value=props.page==='A31'?id.value:''; claimSelected.value=''; ruleId.value=''; worker.value=workers[0]!.id
  form.value=freshForm()
  if (props.page==='A29') {
    form.value.type=''
    if(event.value){Object.assign(form.value,event.value); uploads.value=[...event.value.cover]}
  } else if (props.page==='M30' && lost.value?.owner===actor.value.id) {
    Object.assign(form.value,lost.value); uploads.value=[...lost.value.photos]
  } else if (props.page==='M18' && typeof route.query.building==='string') {
    form.value.building=buildings.includes(route.query.building)?route.query.building:buildings[0]!
    form.value.location=typeof route.query.location==='string'?route.query.location:''
  }
  formVersion.value++
}
watch(() => [props.page,route.fullPath,actor.value.id],reset,{immediate:true})
function canLeave() {
  return !pending.value || window.confirm('还有 '+pending.value+' 张图片待上传，确定离开吗？')
}
onBeforeRouteLeave(canLeave)
onBeforeRouteUpdate(canLeave)
function unload(e:BeforeUnloadEvent) { if(pending.value){ e.preventDefault(); e.returnValue='' } }
function sync(e:StorageEvent) { if(e.key===key || e.key===null) state.value=read() }
let timer: ReturnType<typeof setInterval>
onMounted(()=>{
  window.addEventListener('beforeunload',unload); window.addEventListener('storage',sync)
  reconcile()
  timer=setInterval(()=>{now.value=Date.now();reconcile()},30000)
})
onUnmounted(()=>{ window.removeEventListener('beforeunload',unload); window.removeEventListener('storage',sync); clearInterval(timer) })
function record(row: {history:RecordBase['history']}, action:string, detail='', by=actor.value.name) {
  row.history.push({at:stamp(),actor:by,action,note:detail})
}
function base(prefix:string):RecordBase {
  return {id:makeId(prefix),owner:actor.value.id,name:actor.value.name,history:[]}
}
function message(to:string,title:string,body:string,page:string,recordId:string) {
  try { notify(to,title,body,path(page,recordId)) } catch { notice.value='记录已保存，消息写入失败。' }
}
function update(action:string, change:(latest:State)=>string, after?:(recordId:string)=>void) {
  error.value=''; notice.value=''
  let recordId:string
  try {
    const latest=read()
    recordId=change(latest)
    localStorage.setItem(key,JSON.stringify(latest))
    state.value=latest
  } catch (exception) {
    error.value=exception instanceof DOMException && exception.name==='QuotaExceededError'
      ? '设备存储空间不足，请减少图片数量后重试。'
      : exception instanceof Error ? exception.message : '保存失败，请重试。'
    return
  }
  notice.value=action+'已保存。'
  try { audit(action,recordId) } catch { notice.value='记录已保存，审计日志写入失败。' }
  after?.(recordId)
}
function requireValue(value:unknown, message:string): asserts value { if (!value) throw new Error(message) }
function requireNote() { requireValue(note.value.trim(),'请填写处理说明。'); return note.value.trim() }
function reconcile() {
  const expired=state.value.repairs.filter(row=>row.status==='待确认' && !!row.confirmationAt && row.confirmationAt<=Date.now())
  if(!expired.length) return
  update('自动确认工单',latest=>{
    for(const row of latest.repairs.filter(row=>expired.some(old=>old.id===row.id) && row.status==='待确认' && row.confirmationAt<=Date.now())) {
      row.status='已完成'; record(row,'自动确认完工','完工后 72 小时未提出返修。','系统')
    }
    return expired.map(row=>row.id).join('、')
  })
}
function assign(row:Repair, personId:string, hours:number) {
  row.status='待接单'; row.worker=personId; row.assignedAt=Date.now(); row.dueAt=row.assignedAt+hours*3600000; row.reminded=false
}
function submitRepair() {
  let assignee=''
  update('提交报修',latest=>{
    const f=form.value
    requireValue(f.location.trim() && f.description.trim() && f.contact.trim(),'请填写具体位置、故障描述和联系时段。')
    requireValue(!pending.value,'请等待故障照片上传完成。')
    const row:Repair={...base('BX'),building:f.building,location:f.location.trim(),description:f.description.trim(),category:f.category||suggestions(f.description),contact:f.contact.trim(),photos:uploads.value,proof:[],worker:'',status:'待受理',assignedAt:0,dueAt:Date.now()+24*3600000,confirmationAt:0,reminded:false}
    record(row,'提交报修')
    const rule=latest.rules.find(item=>item.automatic && item.building===row.building && item.category===row.category)
    if(rule){ assign(row,rule.worker,rule.hours); assignee=rule.worker; record(row,'自动派单',workerName(rule.worker),'系统') }
    latest.repairs.unshift(row); return row.id
  },recordId=>{
    message('logistics','新报修工单',recordId,'A23',recordId)
    if(assignee) message(assignee,'新维修任务',recordId,'M20',recordId)
    void go('M20',recordId)
  })
}
function repairAction(action:string) {
  let recipient=''
  let displaced=''
  update(action,latest=>{
    const row=latest.repairs.find(item=>item.id===id.value)
    requireValue(row,'工单不存在。')
    const from=row.status
    const owner=row.owner===actor.value.id && props.page==='M20'
    const assigned=technician.value && row.worker===actor.value.id && props.page==='M20'
    const manager=dispatch.value && props.page==='A23'
    let detail=note.value.trim()
    switch(action) {
      case '受理': requireValue(manager && from==='待受理','工单状态已变更。'); row.status='待派单'; break
      case '要求补充': requireValue(manager && ['待受理','待派单'].includes(from),'工单状态已变更。'); detail=requireNote(); row.status='待补充'; break
      case '补充材料':
        requireValue(owner && from==='待补充','工单状态已变更。'); requireValue(!pending.value,'请等待照片上传完成。')
        requireValue(detail || uploads.value.length,'请填写说明或上传材料。')
        row.photos.push(...uploads.value); row.status='待受理'; recipient='logistics'; break
      case '派单': case '改派': {
        requireValue(manager && ['待派单','待接单','处理中'].includes(from),'工单状态已变更。')
        const rule=latest.rules.find(item=>item.building===row.building && item.category===row.category)
        requireValue(workers.some(item=>item.id===worker.value),'请选择维修人员。')
        if(action==='改派'){ detail=requireNote(); displaced=row.worker===worker.value?'':row.worker }
        assign(row,worker.value,rule?.hours??24); recipient=row.worker
        detail=workerName(row.worker)+(detail?' · '+detail:''); break
      }
      case '督办': requireValue(manager && ['待接单','处理中'].includes(from),'工单状态已变更。'); row.reminded=true; recipient=row.worker; break
      case '接单': requireValue(assigned && from==='待接单','工单状态已变更。'); row.status='处理中'; break
      case '退回调度': requireValue(assigned && ['待接单','处理中'].includes(from),'工单状态已变更。'); detail=requireNote(); requireValue(!pending.value || window.confirm('还有 '+pending.value+' 张图片待上传，确定退回吗？'),'请继续上传或移除待上传的图片。'); row.status='待派单'; row.worker=''; recipient='logistics'; break
      case '记录维修过程': requireValue(assigned && from==='处理中','工单状态已变更。'); detail=requireNote(); break
      case '提交完工':
        requireValue(assigned && from==='处理中','工单状态已变更。')
        requireValue(!pending.value && proof.value.length,'请至少成功上传一张完工图片。')
        row.proof=[...proof.value]; row.status='待确认'; row.confirmationAt=Date.now()+72*3600000; break
      case '确认完工': requireValue(owner && from==='待确认','工单状态已变更。'); row.status='已完成'; break
      case '要求返修': requireValue(owner && from==='待确认','工单状态已变更。'); detail=requireNote(); row.status='待派单'; row.confirmationAt=0; row.worker=''; recipient='logistics'; break
      case '评价维修':
        requireValue(owner && from==='已完成' && row.rating===undefined,'工单已评价或状态已变更。')
        row.rating=rating.value; detail=rating.value+' 星'+(detail?' · '+detail:''); break
      default: throw new Error('未知操作。')
    }
    if(!recipient && row.owner!==actor.value.id) recipient=row.owner
    record(row,action,detail)
    return row.id
  },recordId=>{
    if(recipient) message(recipient,'报修'+action,recordId,recipient==='logistics'?'A23':'M20',recordId)
    if(displaced) message(displaced,'维修任务已改派',recordId,'M21',recordId)
    note.value=''
    if(action!=='记录维修过程'){ uploads.value=[]; proof.value=[]; pending.value=0; formVersion.value++ }
  })
}
function saveRule() {
  update('保存派单规则',latest=>{
    requireValue(dispatch.value,'当前身份无权配置派单。')
    const f=form.value
    requireValue(f.category && f.hours>=1 && f.hours<=168 && Number.isInteger(f.hours),'请选择故障类别并填写 1–168 小时的时限。')
    requireValue(!latest.rules.some(row=>row.id!==ruleId.value && row.building===f.building && row.category===f.category),'该区域和类别已有派单规则。')
    const row={id:ruleId.value||makeId('RULE'),building:f.building,category:f.category,worker:worker.value,hours:f.hours,automatic:f.automatic}
    latest.rules=latest.rules.filter(item=>item.id!==row.id)
    latest.rules.push(row); return row.id
  },()=>{ruleId.value=''; form.value=freshForm()})
}
function editRule(row:State['rules'][number]) {
  ruleId.value=row.id; Object.assign(form.value,row); worker.value=row.worker
}
function saveEvent(publish:boolean) {
  update(publish?'发布活动':'保存活动',latest=>{
    requireValue(operate.value,'当前身份无权编辑活动。')
    const f=form.value
    requireValue(f.title.trim() && f.type && f.location.trim() && f.description.trim() && f.condition.trim(),'请填写活动名称、类型、地点、介绍和报名条件。')
    requireValue(f.start && f.end && f.deadline && f.start<f.end && f.deadline<=f.start,'请核对活动和报名截止时间。')
    requireValue(f.capacity>=1 && Number.isInteger(f.capacity) && !pending.value,'请填写有效名额并完成封面上传。')
    const previous=latest.events.find(row=>row.id===id.value)
    requireValue(!id.value || (previous && previous.status!=='已取消'),'活动不存在或已取消。')
    requireValue(!previous || f.capacity>=activeBookings(previous).length,'名额不能少于当前有效报名人数。')
    if(publish && previous?.status!=='已发布') requireValue(new Date(f.deadline).getTime()>Date.now(),'发布时需设置尚未截止的报名时间。')
    const row:Event=previous??{...base('HD'),title:'',type:'',building:'',location:'',description:'',cover:[],start:'',end:'',deadline:'',capacity:0,condition:'',status:'草稿',bookings:[]}
    Object.assign(row,{title:f.title.trim(),type:f.type,building:f.building,location:f.location.trim(),description:f.description.trim(),cover:uploads.value,start:f.start,end:f.end,deadline:f.deadline,capacity:f.capacity,condition:f.condition.trim(),status:publish?'已发布':row.status})
    record(row,publish?'发布活动':'保存活动')
    if(!previous) latest.events.unshift(row)
    return row.id
  },()=>void go('A28'))
}
function eventAction(action:string, target=actor.value.id) {
  let cancelled:string[]=[]
  update(action,latest=>{
    const row=latest.events.find(item=>item.id===id.value)
    requireValue(row && row.status==='已发布','活动未发布或已取消。')
    const entry=row.bookings.find(item=>item.owner===target)
    const now=Date.now(), start=new Date(row.start).getTime(), end=new Date(row.end).getTime()
    if(action==='报名') {
      requireValue(now<new Date(row.deadline).getTime() && available(row)>0,'报名已截止或名额已满。')
      requireValue(!entry || entry.status==='已取消','您已报名该活动。')
      if(entry){entry.status='已报名';entry.at=stamp()}
      else row.bookings.push({owner:actor.value.id,name:actor.value.name,status:'已报名',at:stamp()})
    } else if(action==='取消报名') {
      requireValue(entry?.status==='已报名' && now<start,'当前无法取消报名。'); entry.status='已取消'
    } else if(action==='签到') {
      requireValue((target===actor.value.id || operate.value) && entry?.status==='已报名' && now>=start && now<=end,'签到仅在活动时间内开放，且须有有效报名。'); entry.status='已签到'
    } else if(action==='取消活动') {
      requireValue(operate.value,'当前身份无权取消活动。'); requireNote()
      row.status='已取消'; cancelled=activeBookings(row).map(item=>item.owner)
    }
    record(row,action,action==='取消活动'?note.value:target)
    return row.id
  },recordId=>{
    for(const recipient of cancelled) message(recipient,'活动已取消',note.value,'M27',recordId)
    note.value=''
  })
}
function exportRoster() {
  if(!operate.value || !event.value) return
  const encode=(value:string)=>'"'+(/^[=+@\-\t\r]/.test(value)?"'":'')+value.replaceAll('"','""')+'"'
  const csv='\uFEFF'+[['姓名','身份编号','状态','报名时间'],...event.value.bookings.map(row=>[row.name,row.owner,row.status,row.at])].map(row=>row.map(encode).join(',')).join('\n')
  const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'}))
  const link=document.createElement('a'); link.href=url; link.download=event.value.id+'-活动名单.csv'; link.click()
  setTimeout(()=>URL.revokeObjectURL(url),0); audit('导出活动名单',event.value.id)
}
function submitLost() {
  update('提交失物审核',latest=>{
    const f=form.value
    requireValue(f.title.trim() && f.description.trim() && f.date && f.category && f.clue.trim() && f.method.trim(),'请填写公开信息、核验线索和交接方式。')
    requireValue(!pending.value,'请等待图片上传完成。')
    const previous=latest.lost.find(row=>row.id===id.value)
    requireValue(!id.value || (previous?.owner===actor.value.id && ['待审核','已驳回','已下架'].includes(previous.status)),'当前记录不可编辑。')
    const row:Lost=previous??{...base('SW'),title:'',type:'',category:'',building:'',date:'',description:'',photos:[],status:'待审核',claims:[]}
    Object.assign(row,{title:f.title.trim(),type:f.type,category:f.category,building:f.building,date:f.date,description:f.description.trim(),photos:uploads.value,status:'待审核',clue:f.clue.trim(),method:f.method.trim()})
    record(row,'提交失物审核')
    if(!previous) latest.lost.unshift(row)
    return row.id
  },recordId=>{message('operator','失物信息待审核',recordId,'A31',recordId);void go('M31',recordId)})
}
function lostAction(action:string, recordId:string, claimId='') {
  let to=''
  let toPage='M31'
  update(action,latest=>{
    const row=latest.lost.find(item=>item.id===recordId)
    requireValue(row,'失物记录不存在。')
    const claim=row.claims.find(item=>item.id===claimId)
    const owner=row.owner===actor.value.id
    let detail=''
    if(action==='通过审核'||action==='驳回'||action==='下架') {
      requireValue(operate.value && row.status===(action==='下架'?'已发布':'待审核'),'记录状态已变更。')
      if(action!=='通过审核') detail=requireNote()
      if(action==='下架') requireValue(!row.claims.some(item=>['待核验','待交接','有争议'].includes(item.status)),'请先处理未完成的认领。')
      row.status=action==='通过审核'?'已发布':action==='下架'?'已下架':'已驳回'; to=row.owner
    } else if(action==='提交线索') {
      requireValue(!owner && row.status==='已发布' && !row.claims.some(item=>item.owner===actor.value.id && !['未通过','争议已结案'].includes(item.status)),'当前无法重复提交认领。')
      const entry:Claim={...base('CL'),clue:requireNote(),status:'待核验',method:'',confirmed:[]}
      record(entry,action);row.claims.push(entry);to=row.owner
    } else if(action==='结案') {
      requireValue(owner && row.status==='已发布' && !row.claims.some(item=>['待核验','待交接','有争议'].includes(item.status)),'请先处理未完成的认领。');row.status='已结案'
    } else {
      requireValue(claim,'认领记录不存在。')
      if(action==='核验通过' || action==='核验未通过') {
        requireValue(owner && row.status==='已发布' && claim.status==='待核验','认领状态已变更。')
        if(action==='核验通过'){
          requireValue(!row.claims.some(item=>item.status==='待交接'),'已有一项认领正在交接。')
          claim.method=note.value.trim()||row.method||''
          requireValue(claim.method,'请填写交接方式。');claim.status='待交接'
        } else {detail=requireNote();claim.status='未通过'}
        to=claim.owner
      } else if(action==='确认归还') {
        requireValue((owner||claim.owner===actor.value.id) && claim.status==='待交接' && !claim.confirmed.includes(actor.value.id),'当前无法确认交接。')
        claim.confirmed.push(actor.value.id)
        if(claim.confirmed.length===2){
          claim.status='已归还';row.status='已结案'
          for(const other of row.claims.filter(item=>item.status==='待核验')) {
            other.status='未通过';record(other,'认领结束','物品已由双方确认归还。','系统')
          }
        }
        to=owner?claim.owner:row.owner
      } else if(action==='提交争议') {
        requireValue((owner||claim.owner===actor.value.id) && claim.status==='待交接','认领状态已变更。')
        detail=requireNote();claim.status='有争议';to='operator';toPage='A32'
      } else if(action==='处理争议') {
        requireValue(operate.value && claim.status==='有争议','争议状态已变更。')
        detail=requireNote();claim.status='争议已结案';to=claim.owner
      }
      record(claim,action,detail)
    }
    record(row,action,action==='驳回'||action==='下架'?detail:'')
    return row.id
  },savedId=>{if(to)message(to,'失物'+action,savedId,toPage,savedId);note.value=''})
}
function submitFeedback() {
  update('提交反馈',latest=>{
    requireValue(form.value.category && form.value.description.trim() && !pending.value,'请填写分类、描述并等待附件上传。')
    const row={...base('FK'),category:form.value.category,description:form.value.description.trim(),photos:uploads.value,status:'待处理',assignee:'',reply:''}
    record(row,'提交反馈');latest.feedback.unshift(row);return row.id
  },recordId=>{message('operator','新意见反馈',recordId,'A33',recordId);void go('M34',recordId)})
}
function feedbackAction(action:string,recordId:string) {
  let to=''
  update(action,latest=>{
    const row=latest.feedback.find(item=>item.id===recordId)
    requireValue(row,'反馈记录不存在。')
    const owner=row.owner===actor.value.id && props.page==='M34'
    const manager=props.page==='A33' && (operate.value || row.assignee===actor.value.role)
    let detail=''
    if(action==='追加说明') {
      requireValue(owner && row.status!=='已关闭','当前无法追加说明。');detail=requireNote();to=row.assignee||'operator'
    } else if(action==='评价反馈') {
      requireValue(owner && !!row.reply && row.rating===undefined,'反馈已评价或尚无回复。');row.rating=rating.value;detail=rating.value+' 星'
    } else {
      requireValue(manager && row.status!=='已关闭','当前无法处理。')
      if(action==='分派') {row.assignee=department.value;row.status='处理中';detail=departments.find(item=>item.id===department.value)?.name??'';to=department.value}
      if(action==='调整分类') {requireValue(category.value,'请选择目标分类。');row.category=category.value;detail=row.category}
      if(action==='回复') {detail=requireNote();row.reply=detail;row.status='已回复';to=row.owner}
      if(action==='关闭') {detail=requireNote();row.status='已关闭';to=row.owner}
    }
    record(row,action,detail);return row.id
  },savedId=>{if(to)message(to,'反馈'+action,savedId,action==='分派'||action==='追加说明'?'A33':'M34',savedId);note.value=''})
}
</script>

<template>
  <div class="operations">
    <p v-if="hidden" class="op-panel" role="status">当前身份无权查看此页面。</p>
    <template v-else>
      <p v-if="error" role="alert" class="op-error">{{ error }}</p>
      <p v-if="notice" role="status" class="op-notice">{{ notice }}</p>

      <form v-if="page==='M18'" class="op-panel" @submit.prevent="submitRepair">
        <div class="op-fields">
          <label>校园地点<select v-model="form.building"><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
          <label>具体位置<input v-model="form.location" required maxlength="100" placeholder="如 204 教室讲台"></label>
        </div>
        <label>故障描述<textarea v-model="form.description" required maxlength="500" rows="4" /></label>
        <div class="op-fields">
          <label>故障类别<select v-model="form.category"><option value="">采用建议：{{ suggestions(form.description) }}</option><option v-for="item in categories" :key="item">{{ item }}</option></select></label>
          <label>联系时段<input v-model="form.contact" required maxlength="100" placeholder="如工作日 14:00–17:00"></label>
        </div>
        <Photos :key="formVersion" v-model="uploads" label="故障照片" @pending="pending=$event" />
        <div class="op-actions"><button type="submit">提交报修</button><RouterLink :to="path('M19')">我的报修</RouterLink></div>
      </form>

      <template v-else-if="['M19','M21','A22'].includes(page)">
        <div class="op-panel op-fields">
          <label>处理状态<select v-model="status"><option value="">全部状态</option><option v-for="item in page==='M21'?['待接单','处理中','临近超时','超时','待确认','已完成']:[...repairStates,...(page==='A22'?['超时','退回调度']:[])]" :key="item">{{ item }}</option></select></label>
          <template v-if="page==='A22'">
            <label>负责区域<select v-model="place"><option value="">全部区域</option><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>故障类别<select v-model="category"><option value="">全部类别</option><option v-for="item in categories" :key="item">{{ item }}</option></select></label>
            <label>维修人员<select v-model="person"><option value="">全部人员</option><option v-for="item in workers" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
            <RouterLink :to="path('A24')">配置派单规则</RouterLink>
          </template>
          <RouterLink v-if="page==='M19'" :to="path('M18')">提交报修</RouterLink>
        </div>
        <div v-for="row in repairs" :key="row.id" class="op-panel op-item">
          <div><RouterLink :to="path(page==='A22'?'A23':'M20',row.id)">{{ row.building }} · {{ row.location }}</RouterLink>
            <p>{{ row.id }} · {{ row.category }} · {{ workerName(row.worker) }}</p><small>{{ row.history.at(-1)?.action }} · {{ formatDate(row.history.at(-1)?.at||'') }}</small></div>
          <div class="op-badges"><span class="op-badge">{{ row.status }}</span><span v-if="isOverdue(row,now)" class="op-badge danger">已超时</span></div>
        </div>
        <p v-if="!repairs.length" class="op-panel">暂无符合条件的工单。</p>
      </template>

      <template v-else-if="['M20','A23'].includes(page)">
        <template v-if="repair">
          <section class="op-panel">
            <div class="op-item"><h2>{{ repair.building }} · {{ repair.location }}</h2><span class="op-badge">{{ repair.status }}</span></div>
            <p>{{ repair.id }} · {{ repair.category }} · 报修人 {{ repair.name }}</p>
            <p class="op-copy">{{ repair.description }}</p>
            <p>联系时段 {{ repair.contact }} · 维修人员 {{ workerName(repair.worker) }}</p>
            <p>响应时限 {{ formatDate(repair.dueAt) }}<span v-if="isOverdue(repair,now)" class="op-badge danger">已超时</span></p>
            <p v-if="repair.status==='待确认'">自动确认时间 {{ formatDate(repair.confirmationAt) }}</p>
            <p v-if="repair.rating">评分 {{ repair.rating }} / 5</p>
            <div v-if="repair.photos.length"><h3>故障与补充材料</h3><div class="op-photos"><a v-for="(photo,index) in repair.photos" :key="index" :href="photo.url" :download="photo.name"><img :src="photo.url" :alt="photo.name"></a></div></div>
            <div v-if="repair.proof.length"><h3>完工凭证</h3><div class="op-photos"><a v-for="(photo,index) in repair.proof" :key="index" :href="photo.url" :download="photo.name"><img :src="photo.url" :alt="photo.name"></a></div></div>
          </section>
          <section v-if="page==='A23' && ['待受理','待派单','待接单','处理中'].includes(repair.status)" class="op-panel">
            <h2>调度操作</h2>
            <label v-if="repair.status!=='待受理'">维修人员<select v-model="worker"><option v-for="item in workers" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
            <label>处理说明<textarea v-model="note" rows="2" maxlength="500" /></label>
            <div class="op-actions">
              <button v-if="repair.status==='待受理'" @click="repairAction('受理')">受理</button>
              <button v-if="['待受理','待派单'].includes(repair.status)" class="secondary" @click="repairAction('要求补充')">要求报修人补充</button>
              <button v-if="repair.status==='待派单'" @click="repairAction('派单')">派单</button>
              <template v-if="['待接单','处理中'].includes(repair.status)"><button @click="repairAction('改派')">改派</button><button class="secondary" @click="repairAction('督办')">督办</button></template>
            </div>
          </section>
          <section v-if="page==='M20' && technician && repair.worker===actor.id && ['待接单','处理中'].includes(repair.status)" class="op-panel">
            <h2>维修处理</h2>
            <label>现场记录或退回原因<textarea v-model="note" rows="3" maxlength="500" /></label>
            <Photos v-if="repair.status==='处理中'" :key="formVersion" v-model="proof" label="完工照片" deferred @pending="pending=$event" />
            <div v-if="pending" role="status">还有 {{ pending }} 张图片待上传</div>
            <div class="op-actions">
              <button v-if="repair.status==='待接单'" @click="repairAction('接单')">接单</button>
              <template v-else><button @click="repairAction('提交完工')">提交完工</button><button class="secondary" @click="repairAction('记录维修过程')">记录维修过程</button></template>
              <button class="secondary" @click="repairAction('退回调度')">退回调度改派</button>
            </div>
          </section>
          <section v-if="page==='M20' && repair.owner===actor.id && (['待补充','待确认'].includes(repair.status) || repair.status==='已完成' && !repair.rating)" class="op-panel">
            <h2>报修人操作</h2>
            <label v-if="repair.status==='已完成'">维修评分<select v-model.number="rating"><option v-for="n in 5" :key="n" :value="n">{{ n }} 星</option></select></label>
            <label>{{ repair.status==='待确认'?'返修原因':'补充说明' }}<textarea v-model="note" rows="2" maxlength="500" /></label>
            <Photos v-if="repair.status==='待补充'" :key="formVersion" v-model="uploads" label="补充材料" @pending="pending=$event" />
            <div class="op-actions">
              <button v-if="repair.status==='待补充'" @click="repairAction('补充材料')">提交补充材料</button>
              <template v-else-if="repair.status==='待确认'"><button @click="repairAction('确认完工')">确认完工</button><button class="secondary" @click="repairAction('要求返修')">要求返修</button></template>
              <button v-else @click="repairAction('评价维修')">提交评价</button>
            </div>
          </section>
          <section class="op-panel"><h2>工单时间线</h2><ol class="op-history">
            <li v-for="(entry,index) in [...repair.history].reverse()" :key="index"><strong>{{ entry.action }}</strong> · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li>
          </ol></section>
        </template>
        <p v-else class="op-panel">工单不存在，或当前身份无权查看。</p>
      </template>

      <template v-else-if="page==='A24'">
        <form class="op-panel" @submit.prevent="saveRule">
          <h2>{{ ruleId?'编辑派单规则':'新建派单规则' }}</h2>
          <div class="op-fields">
            <label>负责区域<select v-model="form.building"><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>故障类别<select v-model="form.category" required><option value="">请选择</option><option v-for="item in categories" :key="item">{{ item }}</option></select></label>
            <label>维修人员<select v-model="worker"><option v-for="item in workers" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
            <label>响应时限（小时）<input v-model.number="form.hours" type="number" min="1" max="168" required></label>
          </div>
          <label class="op-inline"><input v-model="form.automatic" type="checkbox"> 对匹配的新报修自动派单</label>
          <div class="op-actions"><button type="submit">保存规则</button><button v-if="ruleId" class="secondary" type="button" @click="reset">取消编辑</button></div>
        </form>
        <div v-for="row in state.rules" :key="row.id" class="op-panel op-item"><div><strong>{{ row.building }} · {{ row.category }}</strong><p>{{ workerName(row.worker) }} · {{ row.hours }} 小时 · {{ row.automatic?'自动派单':'手动派单' }}</p></div><button class="secondary" @click="editRule(row)">编辑</button></div>
      </template>

      <template v-else-if="['M26','M28','A28'].includes(page)">
        <div class="op-panel op-fields">
          <template v-if="page!=='M28'">
            <label>活动分类<select v-model="category"><option value="">全部分类</option><option v-for="item in eventTypes" :key="item">{{ item }}</option></select></label>
            <label>活动区域<select v-model="place"><option value="">全部区域</option><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>活动日期<input v-model="date" type="date"></label>
          </template>
          <label v-if="page==='A28'">发布状态<select v-model="status"><option value="">全部状态</option><option>草稿</option><option>已发布</option><option>已取消</option></select></label>
          <RouterLink :to="path(page==='A28'?'A29':page==='M26'?'M28':'M26')">{{ page==='A28'?'新建活动':page==='M26'?'我的活动':'浏览活动' }}</RouterLink>
        </div>
        <article v-for="row in events" :key="row.id" class="op-panel">
          <div class="op-item"><RouterLink :to="path(page==='A28'?'A30':'M27',row.id)"><strong>{{ row.title }}</strong></RouterLink>
            <span class="op-badge">{{ page==='M28'?(row.status==='已取消'?'活动已取消':row.bookings.find(item=>item.owner===actor.id)?.status):row.status }}</span></div>
          <p>{{ row.type }} · {{ row.building }} · {{ row.location }} · {{ formatDate(row.start) }}</p>
          <p v-if="page==='M26'">剩余 {{ available(row) }} / {{ row.capacity }} 席</p>
          <div v-if="page==='A28'" class="op-actions"><span>有效报名 {{ activeBookings(row).length }} / {{ row.capacity }}</span><RouterLink v-if="row.status!=='已取消'" :to="path('A29',row.id)">编辑</RouterLink><RouterLink :to="path('A30',row.id)">名单与签到</RouterLink></div>
        </article>
        <p v-if="!events.length" class="op-panel">暂无符合条件的活动。</p>
      </template>

      <form v-else-if="page==='A29'" class="op-panel" @submit.prevent="saveEvent(false)">
        <p v-if="id && (!event || event.status==='已取消')" role="status">活动不存在或已取消。</p>
        <template v-else>
          <label>活动名称<input v-model="form.title" required maxlength="100"></label>
          <div class="op-fields">
            <label>活动类型<select v-model="form.type" required><option value="">请选择</option><option v-for="item in eventTypes" :key="item">{{ item }}</option></select></label>
            <label>活动区域<select v-model="form.building"><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>详细地点<input v-model="form.location" required maxlength="100"></label>
            <label>可报名人数<input v-model.number="form.capacity" type="number" min="1" required></label>
            <label>开始时间<input v-model="form.start" type="datetime-local" required></label>
            <label>结束时间<input v-model="form.end" type="datetime-local" required></label>
            <label>报名截止时间<input v-model="form.deadline" type="datetime-local" required></label>
          </div>
          <label>报名条件<input v-model="form.condition" required maxlength="200"></label>
          <label>活动介绍<textarea v-model="form.description" required rows="4" maxlength="1200" /></label>
          <Photos :key="formVersion" v-model="uploads" label="活动封面" :max="1" @pending="pending=$event" />
          <div class="op-actions"><button type="submit">{{ event?.status==='已发布'?'保存已发布活动':'保存草稿' }}</button><button v-if="event?.status!=='已发布'" type="button" class="secondary" @click="saveEvent(true)">发布活动</button></div>
        </template>
      </form>

      <template v-else-if="['M27','A30'].includes(page)">
        <template v-if="event && (page==='A30' || event.status==='已发布' || booking)">
          <section class="op-panel">
            <div class="op-item"><h2>{{ event.title }}</h2><span class="op-badge">{{ event.status }}</span></div>
            <img v-if="event.cover[0]" class="op-cover" :src="event.cover[0].url" :alt="event.title">
            <p>{{ event.type }} · {{ event.building }} · {{ event.location }}</p>
            <p>活动时间 {{ formatDate(event.start) }} 至 {{ formatDate(event.end) }}</p>
            <p>报名截止 {{ formatDate(event.deadline) }} · 剩余 {{ available(event) }} / {{ event.capacity }} 席</p>
            <p>参加条件 {{ event.condition }}</p><p class="op-copy">{{ event.description }}</p>
            <p v-if="event.status==='已取消'">取消原因 {{ [...event.history].reverse().find(entry=>entry.action==='取消活动')?.note }}</p>
            <template v-if="page==='M27'">
              <p v-if="booking">我的状态 <span class="op-badge">{{ event.status==='已取消'?'活动已取消':booking.status }}</span></p>
              <div v-if="event.status==='已发布'" class="op-actions">
                <button v-if="(!booking || booking.status==='已取消') && now<new Date(event.deadline).getTime() && available(event)>0" @click="eventAction('报名')">报名</button>
                <p v-else-if="!booking || booking.status==='已取消'">{{ now>=new Date(event.deadline).getTime()?'报名已截止':'名额已满' }}</p>
                <button v-if="booking?.status==='已报名' && now<new Date(event.start).getTime()" class="secondary" @click="eventAction('取消报名')">取消报名</button>
                <button v-if="booking?.status==='已报名' && now>=new Date(event.start).getTime() && now<=new Date(event.end).getTime()" @click="eventAction('签到')">签到</button>
              </div>
            </template>
          </section>
          <section v-if="page==='A30'" class="op-panel">
            <div class="op-item"><h2>报名与签到名单</h2><button class="secondary" @click="exportRoster">导出 CSV</button></div>
            <div v-for="row in event.bookings" :key="row.owner" class="op-item"><p>{{ row.name }} · {{ row.owner }} · {{ row.status }} · {{ formatDate(row.at) }}</p><button v-if="event.status==='已发布' && row.status==='已报名' && now>=new Date(event.start).getTime() && now<=new Date(event.end).getTime()" @click="eventAction('签到',row.owner)">确认签到</button></div>
            <p v-if="!event.bookings.length">暂无报名记录。</p>
            <template v-if="event.status==='已发布'"><label>取消原因<textarea v-model="note" rows="2" maxlength="500" /></label><div><button class="secondary" @click="eventAction('取消活动')">取消活动</button></div></template>
          </section>
        </template>
        <p v-else class="op-panel">活动不存在或暂不可查看。</p>
      </template>

      <template v-else-if="['M29','M32','A31'].includes(page)">
        <div class="op-panel op-fields">
          <template v-if="page!=='M32'">
            <label>关键词<input v-model="search" placeholder="输入物品名称"></label>
            <label>物品类型<select v-model="category"><option value="">全部类型</option><option v-for="item in itemTypes" :key="item">{{ item }}</option></select></label>
            <label>所在区域<select v-model="place"><option value="">全部区域</option><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>物品日期<input v-model="date" type="date"></label>
            <label>{{ page==='M29'?'信息类型':'审核状态' }}<select v-model="status"><option value="">全部</option><option v-for="item in page==='M29'?['寻物','招领']:['待审核','已发布','已驳回','已下架','已结案']" :key="item">{{ item }}</option></select></label>
          </template>
          <div class="op-actions">
            <RouterLink v-if="page!=='A31'" :to="path('M30')">发布失物信息</RouterLink>
            <RouterLink :to="path(page==='M29'?'M32':page==='A31'?'A32':'M29')">{{ page==='M29'?'我的失物':page==='A31'?'认领记录':'浏览失物信息' }}</RouterLink>
          </div>
        </div>
        <article v-for="row in lostRows" :key="row.id" class="op-panel">
          <div class="op-item">
            <button v-if="page==='A31'" class="secondary" @click="expanded=expanded===row.id?'':row.id; note=''">{{ row.title }}</button>
            <RouterLink v-else :to="path('M31',row.id)"><strong>{{ row.title }}</strong></RouterLink>
            <span class="op-badge">{{ row.status }}</span>
          </div>
          <p>{{ row.type }} · {{ row.category }} · {{ row.building }} · {{ row.date }}</p>
          <p v-if="page==='M32' && row.owner!==actor.id">认领状态 {{ row.claims.filter(item=>item.owner===actor.id).at(-1)?.status }}</p>
          <div v-if="page==='A31' && expanded===row.id" class="op-detail">
            <p class="op-copy">{{ row.description }}</p>
            <div class="op-photos"><img v-for="(photo,index) in row.photos" :key="index" :src="photo.url" :alt="photo.name"></div>
            <template v-if="['待审核','已发布'].includes(row.status)">
              <label>驳回或下架原因<textarea v-model="note" rows="2" maxlength="500" /></label>
              <div class="op-actions"><button v-if="row.status==='待审核'" @click="lostAction('通过审核',row.id)">通过审核</button><button v-if="row.status==='待审核'" class="secondary" @click="lostAction('驳回',row.id)">驳回</button><button v-else class="secondary" @click="lostAction('下架',row.id)">下架</button></div>
            </template>
            <ol class="op-history"><li v-for="(entry,index) in [...row.history].reverse()" :key="index">{{ entry.action }} · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li></ol>
          </div>
        </article>
        <p v-if="!lostRows.length" class="op-panel">暂无符合条件的失物记录。</p>
      </template>

      <form v-else-if="page==='M30'" class="op-panel" @submit.prevent="submitLost">
        <p v-if="id && (!lost || lost.owner!==actor.id || !['待审核','已驳回','已下架'].includes(lost.status))" role="status">当前记录不可编辑。</p>
        <template v-else>
          <label>物品名称<input v-model="form.title" required maxlength="100"></label>
          <div class="op-fields">
            <label>信息类型<select v-model="form.type"><option>寻物</option><option>招领</option></select></label>
            <label>物品类型<select v-model="form.category" required><option value="">请选择</option><option v-for="item in itemTypes" :key="item">{{ item }}</option></select></label>
            <label>所在区域<select v-model="form.building"><option v-for="item in buildings" :key="item">{{ item }}</option></select></label>
            <label>物品日期<input v-model="form.date" required type="date" :max="localDate().slice(0,10)"></label>
          </div>
          <label>公开描述<textarea v-model="form.description" required rows="3" maxlength="500" /></label>
          <Photos :key="formVersion" v-model="uploads" label="物品照片" @pending="pending=$event" />
          <label>核验线索（仅发布人可见）<textarea v-model="form.clue" required rows="2" maxlength="500" /></label>
          <label>交接方式（通过核验后向认领人展示）<textarea v-model="form.method" required rows="2" maxlength="500" /></label>
          <div class="op-actions"><button type="submit">提交审核</button><RouterLink :to="path('M32')">我的失物</RouterLink></div>
        </template>
      </form>

      <template v-else-if="page==='M31'">
        <template v-if="lost && lostVisible">
          <section class="op-panel">
            <div class="op-item"><h2>{{ lost.title }}</h2><span class="op-badge">{{ lost.status }}</span></div>
            <p>{{ lost.type }} · {{ lost.category }} · {{ lost.building }} · {{ lost.date }}</p>
            <p class="op-copy">{{ lost.description }}</p>
            <div class="op-photos"><img v-for="(photo,index) in lost.photos" :key="index" :src="photo.url" :alt="photo.name"></div>
            <template v-if="lost.owner===actor.id">
              <p v-if="lost.clue">我的核验线索 {{ lost.clue }}</p><p v-if="lost.method">我的交接方式 {{ lost.method }}</p>
              <div class="op-actions">
                <RouterLink v-if="['待审核','已驳回','已下架'].includes(lost.status)" :to="path('M30',lost.id)">编辑发布信息</RouterLink>
                <button v-if="lost.status==='已发布'" class="secondary" @click="lostAction('结案',lost.id)">结案</button>
              </div>
              <ol class="op-history"><li v-for="(entry,index) in [...lost.history].reverse()" :key="index">{{ entry.action }} · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li></ol>
            </template>
          </section>
          <section v-if="lost.status==='已发布' && lost.owner!==actor.id && !claims.some(item=>!['未通过','争议已结案'].includes(item.status))" class="op-panel">
            <h2>提交核验线索</h2><label>说明与物品有关的特征<textarea v-model="note" rows="3" maxlength="500" /></label><div><button @click="lostAction('提交线索',lost.id)">提交认领</button></div>
          </section>
          <section v-for="claim in claims" :key="claim.id" class="op-panel">
            <div class="op-item"><h2>{{ claim.name }}的认领</h2><span class="op-badge">{{ claim.status }}</span></div>
            <p class="op-copy">{{ claim.clue }}</p>
            <p v-if="claim.method">交接方式 {{ claim.method }}</p>
            <p v-if="claim.confirmed.length">已确认 {{ claim.confirmed.length }} / 2</p>
            <template v-if="lost.owner===actor.id && lost.status==='已发布' && claim.status==='待核验' || claim.status==='待交接'">
              <button v-if="claimSelected!==claim.id" class="secondary" @click="claimSelected=claim.id; note=''">办理认领</button>
              <template v-else>
                <label>{{ claim.status==='待核验'?'交接方式或未通过原因':'争议说明' }}<textarea v-model="note" rows="2" maxlength="500" /></label>
                <div class="op-actions">
                  <template v-if="claim.status==='待核验'"><button @click="lostAction('核验通过',lost.id,claim.id)">核验通过</button><button class="secondary" @click="lostAction('核验未通过',lost.id,claim.id)">核验未通过</button></template>
                  <template v-else><button v-if="!claim.confirmed.includes(actor.id)" @click="lostAction('确认归还',lost.id,claim.id)">确认归还</button><button class="secondary" @click="lostAction('提交争议',lost.id,claim.id)">提交争议</button></template>
                </div>
              </template>
            </template>
            <ol class="op-history"><li v-for="(entry,index) in [...claim.history].reverse()" :key="index">{{ entry.action }} · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li></ol>
          </section>
        </template>
        <p v-else class="op-panel">失物信息不存在，或当前身份无权查看。</p>
      </template>

      <template v-else-if="page==='A32'">
        <div class="op-panel op-fields">
          <label>认领状态<select v-model="status"><option value="">全部状态</option><option v-for="item in ['待核验','未通过','待交接','已归还','有争议','争议已结案']" :key="item">{{ item }}</option></select></label>
          <RouterLink :to="path('A31')">失物审核</RouterLink>
        </div>
        <article v-for="{row,claim} in state.lost.flatMap(row=>row.claims.map(claim=>({row,claim}))).filter(item=>!status || item.claim.status===status)" :key="claim.id" class="op-panel">
          <div class="op-item"><button class="secondary" @click="expanded=expanded===claim.id?'':claim.id; note=''">{{ row.title }} · {{ claim.name }}</button><span class="op-badge">{{ claim.status }}</span></div>
          <p>{{ row.id }} · {{ claim.id }} · 已确认 {{ claim.confirmed.length }} / 2</p>
          <div v-if="expanded===claim.id || id===row.id" class="op-detail">
            <p>提交线索 {{ claim.clue }}</p><p v-if="claim.method">交接方式 {{ claim.method }}</p>
            <ol class="op-history"><li v-for="(entry,index) in [...claim.history].reverse()" :key="index">{{ entry.action }} · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li></ol>
            <template v-if="claim.status==='有争议'"><label>处理结论<textarea v-model="note" rows="2" maxlength="500" /></label><div><button @click="lostAction('处理争议',row.id,claim.id)">处理争议</button></div></template>
          </div>
        </article>
        <p v-if="!state.lost.some(row=>row.claims.some(claim=>!status || claim.status===status))" class="op-panel">暂无符合条件的认领记录。</p>
      </template>

      <form v-else-if="page==='M33'" class="op-panel" @submit.prevent="submitFeedback">
        <label>反馈分类<select v-model="form.category" required><option value="">请选择</option><option v-for="item in feedbackTypes" :key="item">{{ item }}</option></select></label>
        <label>反馈描述<textarea v-model="form.description" required rows="4" maxlength="1200" /></label>
        <Photos :key="formVersion" v-model="uploads" label="附件图片" @pending="pending=$event" />
        <div class="op-actions"><button type="submit">提交反馈</button><RouterLink :to="path('M34')">我的反馈</RouterLink></div>
      </form>

      <template v-else-if="['M34','A33'].includes(page)">
        <div class="op-panel op-fields">
          <RouterLink v-if="page==='M34'" :to="path('M33')">提交反馈</RouterLink>
          <label v-else>处理状态<select v-model="status"><option value="">全部状态</option><option v-for="item in ['待处理','处理中','已回复','已关闭']" :key="item">{{ item }}</option></select></label>
        </div>
        <article v-for="row in feedbackRows" :key="row.id" class="op-panel">
          <div class="op-item"><button class="secondary" :aria-expanded="(expanded || id)===row.id" @click="expanded=(expanded || id)===row.id?'closed':row.id; note=''">{{ row.category }} · {{ row.id }}</button><span class="op-badge">{{ row.status }}</span></div>
          <p class="op-copy">{{ row.description }}</p>
          <div v-if="(expanded || id)===row.id" class="op-detail">
            <p v-if="row.assignee">负责部门 {{ departments.find(item=>item.id===row.assignee)?.name }}</p>
            <div class="op-photos"><img v-for="(photo,index) in row.photos" :key="index" :src="photo.url" :alt="photo.name"></div>
            <p v-if="row.reply" class="op-copy">最新回复 {{ row.reply }}</p>
            <p v-if="row.rating">评分 {{ row.rating }} / 5</p>
            <template v-if="page==='A33' && row.status!=='已关闭'">
              <div class="op-fields"><label>分派部门<select v-model="department"><option v-for="item in departments" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
                <label>调整分类<select v-model="category"><option value="">请选择</option><option v-for="item in feedbackTypes" :key="item">{{ item }}</option></select></label></div>
              <label>回复内容或关闭原因<textarea v-model="note" rows="2" maxlength="1200" /></label>
              <div class="op-actions"><button class="secondary" @click="feedbackAction('分派',row.id)">分派</button><button class="secondary" @click="feedbackAction('调整分类',row.id)">更新分类</button><button @click="feedbackAction('回复',row.id)">回复</button><button class="secondary" @click="feedbackAction('关闭',row.id)">关闭</button></div>
            </template>
            <template v-else-if="page==='M34'">
              <label v-if="row.status!=='已关闭'">补充说明<textarea v-model="note" rows="2" maxlength="1200" /></label>
              <label v-if="row.reply && !row.rating">处理评分<select v-model.number="rating"><option v-for="n in 5" :key="n" :value="n">{{ n }} 星</option></select></label>
              <div class="op-actions"><button v-if="row.status!=='已关闭'" class="secondary" @click="feedbackAction('追加说明',row.id)">追加说明</button><button v-if="row.reply && !row.rating" @click="feedbackAction('评价反馈',row.id)">评价</button></div>
            </template>
            <ol class="op-history"><li v-for="(entry,index) in [...row.history].reverse()" :key="index">{{ entry.action }} · {{ entry.actor }} · {{ formatDate(entry.at) }}<p v-if="entry.note">{{ entry.note }}</p></li></ol>
          </div>
        </article>
        <p v-if="!feedbackRows.length" class="op-panel">暂无符合条件的反馈。</p>
      </template>
    </template>
  </div>
</template>

<style scoped>
.operations {display:grid;gap:12px;min-width:0}
.op-panel {display:grid;gap:12px;padding:18px;background:var(--surface,#fff);border:1px solid var(--line,#dce4eb);border-radius:12px;margin:0;min-width:0}
.op-panel h2,.op-panel h3,.op-panel p {margin:0}
.op-panel h2 {font-size:1.1rem}
.op-panel h3 {font-size:.95rem;margin-bottom:8px}
.op-copy {white-space:pre-wrap;overflow-wrap:anywhere}
.op-item {display:flex;justify-content:space-between;align-items:center;gap:12px;min-width:0}
.op-item p {margin-top:4px}
.op-fields {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(180px,100%),1fr));gap:12px;align-items:end}
.operations label {display:grid;gap:6px;font-weight:600}
.operations input:not([type=checkbox]),.operations select,.operations textarea {font:inherit;font-weight:400;width:100%;min-width:0;padding:9px 10px;border:1px solid var(--line,#dce4eb);border-radius:7px;background:var(--surface,#fff);color:inherit}
.operations textarea {resize:vertical}
.operations .op-inline {display:flex;align-items:center;gap:8px}
.op-actions,.op-badges,.op-photos {display:flex;flex-wrap:wrap;gap:8px;align-items:center}
.operations button {font:inherit;cursor:pointer;padding:8px 12px;border:1px solid var(--accent,#185c64);border-radius:7px;background:var(--accent,#185c64);color:white}
.operations button.secondary {color:var(--accent,#185c64);background:var(--surface,#fff)}
.operations a {color:var(--accent,#185c64);text-decoration:underline;text-underline-offset:3px}
.op-badge {display:inline-block;padding:3px 8px;border-radius:5px;background:#e8f3f1;color:#155b54;white-space:nowrap;font-size:.84rem}
.op-badge.danger,.op-error {background:#fff1eb;color:#922b20}
.op-error,.op-notice {padding:10px 12px;border-radius:8px;margin:0}
.op-notice {background:#e8f3f1;color:#155b54}
.op-history {margin:0;padding-left:20px;display:grid;gap:10px}
.op-history p {white-space:pre-wrap;overflow-wrap:anywhere}
.op-photos img {width:88px;height:88px;object-fit:cover;border-radius:7px}
.op-cover {width:min(100%,480px);max-height:240px;object-fit:cover;border-radius:8px}
.op-detail {display:grid;gap:12px}
</style>
