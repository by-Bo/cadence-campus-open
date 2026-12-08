<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {audit,identity,campusRoles,notify,type Role} from '../../platform'
import {defaultAccess} from '../../pages/access'
import {rooms} from '../../services/campus'
import { buildingLabel, roomBuilding, roomFloor } from '../../services/roomInventory'
import {previewClassOccupancy,saveClassOccupancy} from '../../services/schedule'
import {store,commit,lockAcademic,newId,history,names,courses,className,visibleClasses,localNow,taskStatus,overlap,naturalDates,timeMinutes,downloadCsv,addDays,type Slot} from './academic'

const props=defineProps<{page:string;embedded?:boolean}>()
const route=useRoute()
const title:Record<string,string>={A03:'统一账号管理',A04:'角色与权限',A05:'组织与班级',A07:'学期与校历',A11:'课程管理',A12:'教学班管理',A13:'课表管理',A14:'成绩管理',A15:'考试安排',A16:'考勤任务',A17:'考勤记录',A20:'宿舍资源',A21:'住宿办理'}
const roles=Object.keys(campusRoles) as Role[]
const query=ref(''), message=ref(''), failed=ref(false), busy=ref(false)
const selection=ref(''), reason=ref(''), table=ref(''), importing=ref(false)
const account=ref({id:'',number:'',name:'',roles:[] as Role[],scope:'',enabled:true,forced:true})
const permission=ref({role:'student' as Role,scope:'本人',pages:'',override:false})
const group=ref({id:'',college:'',major:'',year:'',counselor:''})
const tree=ref('')
const course=ref({id:'',name:'',credits:3,description:''})
const classroom=ref({id:'',course:'',teacher:'',students:[] as string[],weights:[{name:'平时成绩',weight:40},{name:'期末考试',weight:60}]})
const timing=ref({id:'',classId:'',roomId:'',week:12,weekday:3,period:1})
const plan=ref({name:'',start:'',weeks:18,periods:[] as typeof store.value.term.periods,changes:{} as typeof store.value.term.changes})
const change=ref({date:'',kind:'休' as '休'|'班'|'补',source:''})
const check=ref<{key:string; conflicts:string[]; blocked:boolean; count:number}>()
const override=ref(false)
const grade=ref({classId:'',rows:{} as Record<string,number[]>,version:''})
const exam=ref({id:'',classId:'',roomId:'',start:'',end:'',note:'',published:true,seats:[] as {student:string;seat:string}[]})
const task=ref({classId:'',start:localNow(),end:'',lessonStart:localNow(),lessonEnd:''})
const attendance=ref({task:'',student:'',status:'已签到'})
const dorm=ref({id:'',label:'',space:'',capacity:4,enabled:true})
const placement=ref({student:'',room:'',bed:1,start:localNow().slice(0,10),action:'入住'})
const allowedClasses=computed(visibleClasses)
const roomOptions=computed(()=>[...new Set([...rooms.map(r=>r.id),'T3-201'])])
const roomGroups = computed(() => {
  const sorted = [...rooms].sort((a, b) => roomBuilding(a).localeCompare(roomBuilding(b), 'zh-CN') || a.number.localeCompare(b.number, 'zh-CN', { numeric:true }))
  const groups = new Map<string, typeof sorted>()
  for (const room of sorted) {
    const floor = roomFloor(room)
    const label = buildingLabel(roomBuilding(room)) + (floor ? ' · ' + floor + ' 层' : '')
    const group = groups.get(label) ?? []
    group.push(room)
    groups.set(label, group)
  }
  return [...groups]
})
const dormSpaces=computed(()=>[{id:'D1-306',name:'一号宿舍楼 306'},...rooms.map(room=>({id:room.id,name:room.name}))])
const students=computed(()=>store.value.accounts.filter(a=>a.roles.includes('student')&&a.enabled))
const teachers=computed(()=>store.value.accounts.filter(a=>a.roles.includes('teacher')&&a.enabled))
const counselors=computed(()=>store.value.accounts.filter(a=>a.roles.includes('counselor')&&a.enabled))
const selectedClass=computed(()=>allowedClasses.value.find(c=>c.id===grade.value.classId))
const selectedGrade=computed(()=>store.value.grades.find(g=>g.classId===grade.value.classId))
const gradeRoster=computed(()=>selectedGrade.value?.published?Object.keys(selectedGrade.value.rows):selectedClass.value?.students||[])
const gradeWeights=computed(()=>selectedGrade.value?.published?selectedGrade.value.weights:selectedClass.value?.weights||[])
const selectedTask=computed(()=>store.value.tasks.find(t=>t.id===attendance.value.task&&allowedClasses.value.some(c=>c.id===t.classId)))
const relevantTasks=computed(()=>store.value.tasks.filter(t=>allowedClasses.value.some(c=>c.id===t.classId)))
const canOverride=computed(()=>identity.value.role==='admin'||Boolean(store.value.roles[identity.value.role]?.override))
const calendarDays=computed(()=>{
 const start=change.value.date||plan.value.start
 if(!start)return []
 const first=start.slice(0,7)+'-01'
 return Array.from({length:31},(_,i)=>addDays(first,i)).filter(date=>date.slice(0,7)===first.slice(0,7))
})
const matching=(...fields:(string|number)[])=>fields.join(' ').toLowerCase().includes(query.value.trim().toLowerCase())
const required=(condition:unknown,error:string)=>{if(!condition)throw new Error(error)}
const plainCopy=<T,>(v:T):T=>JSON.parse(JSON.stringify(v))
async function act(name:string,action:()=>void|Promise<void>,record=true){
 if(busy.value)return
 busy.value=true;failed.value=false;message.value=''
 try{await lockAcademic(action);message.value=name;if(record)audit(name,props.page+' '+selection.value)}
 catch(error){failed.value=true;message.value=error instanceof Error?error.message:String(error)}
 finally{busy.value=false}
}
const adminRights=(role:Role)=>['A','M'].flatMap(prefix=>Array.from({length:40},(_,i)=>prefix+String(i+1).padStart(2,'0'))).filter(code=>defaultAccess(code,role))
function permissionLoad(){
 const r=permission.value.role,saved=store.value.roles[r]
 permission.value={role:r,scope:saved?.scope||'岗位授权范围',pages:(saved?.pages||adminRights(r)).join(', '),override:saved?.override||false}
}
function gradeLoad(){
 const g=selectedGrade.value
 grade.value.version=JSON.stringify(g||null)
 grade.value.rows=Object.fromEntries(gradeRoster.value.map(s=>[s,[...(g?.rows[s]||[])] as number[]]))
}
watch(()=>props.page,()=>{
 query.value='';message.value='';reason.value='';selection.value='';table.value='';importing.value=false;check.value=undefined
 plan.value=plainCopy(store.value.term);permissionLoad()
 grade.value.classId=allowedClasses.value[0]?.id||''
 gradeLoad()
 attendance.value.task=String(route.query.id||'')
},{immediate:true})
watch(()=>grade.value.classId,gradeLoad)
watch(()=>route.query.id,id=>{if(id)attendance.value.task=String(id)})
function accountEdit(id=''){
 const a=store.value.accounts.find(v=>v.id===id)
 account.value=a?plainCopy(a):{id:'',number:'',name:'',roles:[],scope:'',enabled:true,forced:true}
 selection.value=id
}
function accountSave(){return act('账号已保存',()=>{
 const v=plainCopy(account.value)
 required(v.number.trim()&&v.name.trim()&&v.roles.length&&v.scope.trim(),'请填写账号、姓名、身份和范围。')
 commit(s=>{
  const old=s.accounts.find(a=>a.id===v.id)
  required(!s.accounts.some(a=>a.number===v.number.trim()&&a.id!==v.id),'学号或工号已存在。')
  required(v.id!==identity.value.id||v.enabled&&v.roles.includes(identity.value.role),'请保留当前账号所用身份。')
  if(old){const stale=old.enabled!==v.enabled||old.scope!==v.scope||String(old.roles)!==String(v.roles);Object.assign(old,v,{number:v.number.trim(),revision:old.revision+(stale?1:0)})}
  else s.accounts.push({...v,id:newId('ACC'),number:v.number.trim(),password:'Campus123',forced:true,revision:0})
 })
 accountEdit()
})}
function csvLines(){return table.value.trim().split(/\r?\n/).filter(line=>line.trim()).map(line=>line.split(',').map(v=>v.trim()))}
function importAccounts(){return act('批量建档完成',()=>{
 const rows=csvLines()
 commit(s=>{
  rows.forEach(([number,name,role,scope],i)=>{
   required(number&&name&&role&&roles.includes(role as Role)&&scope&&!s.accounts.some(a=>a.number===number),'第 '+(i+1)+' 行字段无效或编号重复。')
   s.accounts.push({id:newId('ACC'),number:number!,name:name!,roles:[role as Role],scope:scope!,enabled:true,password:'Campus123',forced:true,revision:0})
  })
 })
 table.value=''
})}
function approveReset(id:string){return act('已核验申请',()=>{
 commit(s=>{
  const r=s.reset.find(v=>v.id===id)
  if(!r||r.status!=='待核验'||r.expires<Date.now())throw new Error('申请已经处理或过期。')
  r.status='已核验';r.expires=Date.now()+3600000
 })
})}
function permissionSave(){return act('权限已保存',()=>{
 const v=permission.value,pages=[...new Set(v.pages.split(/[，,\s]+/).filter(Boolean))]
 required(pages.every(p=>/^[MA](0[1-9]|[1-3]\d|40)$/.test(p)),'页面编码应为 M01–M40 或 A01–A40。')
 required(v.role!=='admin'||pages.includes('A04')&&pages.includes('A03')&&pages.includes('A02'),'管理员须保留工作台、权限与账号管理。')
 commit(s=>s.roles[v.role]={scope:v.scope.trim(),pages,override:v.override})
})}
function groupSave(){return act('组织关系已保存',()=>{
 const v=plainCopy(group.value)
 required(v.id.trim()&&v.college.trim()&&v.major.trim()&&/^\d{4}$/.test(v.year),'请核对学院、专业、年级和班级。')
 commit(s=>{const old=s.groups.find(g=>g.id===v.id);if(old)Object.assign(old,v);else s.groups.push(v)})
 tree.value=v.college
})}
function courseSave(){return act('课程已保存',()=>{
 const v=plainCopy(course.value)
 required(v.id.trim()&&v.name.trim()&&Number.isFinite(v.credits)&&v.credits>0,'请核对课程编号、名称与学分。')
 commit(s=>{const old=s.courses.find(g=>g.id===v.id);if(old)Object.assign(old,v);else s.courses.push(v)})
})}
function classSave(){return act('教学班已保存',()=>{
 const v=plainCopy(classroom.value)
 required(v.id.trim()&&v.course&&v.teacher&&v.students.length,'请填写编号、课程、教师及学生名单。')
 required(v.weights.length&&v.weights.every(w=>w.name.trim()&&w.weight>0)&&new Set(v.weights.map(w=>w.name.trim())).size===v.weights.length&&Math.abs(v.weights.reduce((sum,w)=>sum+w.weight,0)-100)<0.000001,'分项名称须唯一，权重须合计 100%。')
 commit(s=>{const old=s.classes.find(g=>g.id===v.id);if(old)Object.assign(old,v);else s.classes.push(v)})
})}
function validTerm(){
 const t=plainCopy(plan.value)
 required(t.name.trim()&&t.start&&Number.isInteger(t.weeks)&&t.weeks>=1&&t.weeks<=30,'请填写开学日和 1–30 教学周。')
 required(t.periods.length&&t.periods.every((p,i)=>p.name.trim()&&p.start&&p.end&&p.start<p.end&&timeMinutes(p.start)%5===0&&timeMinutes(p.end)%5===0&&(!i||t.periods[i-1]!.end<=p.start)),'节次须依次排列、互不重叠并按 5 分钟对齐。')
 required(store.value.slots.every(s=>s.week<=t.weeks&&s.period<=t.periods.length),'当前课表仍使用被移除的周次或节次。')
 return t
}
function setMapping(){
 const v=change.value
 if(!v.date){message.value='请选择自然日。';failed.value=true;return}
 if(v.kind!=='休'&&(!v.source||v.source<plan.value.start||v.source>=addDays(plan.value.start,plan.value.weeks*7))){message.value='请选择学期内的原教学日。';failed.value=true;return}
 plan.value.changes[v.date]={kind:v.kind,source:v.kind==='休'?'':v.source}
}
function natural(slot:Slot,term=store.value.term){
 const period=term.periods[slot.period-1]
 if(!period)return []
 return naturalDates(term,slot.week,slot.weekday).map(date=>({roomId:slot.roomId,date,start:timeMinutes(period.start),end:timeMinutes(period.end)}))
}
function termPreview(){return act('已计算自然日影响',()=>{
 const term=validTerm()
 const changed=store.value.slots.filter(slot=>JSON.stringify(natural(slot,term))!==JSON.stringify(natural(slot)))
 const conflicts=changed.filter(slot=>rooms.some(room=>room.id===slot.roomId)).flatMap(slot=>{
  const result=previewClassOccupancy(slot.id,natural(slot,term))
  return [...result.conflicts,...(result.blocked?[slot.id+' · 存在教学或停用冲突']:[])]
 })
 for(const slot of changed){
  const c=store.value.classes.find(value=>value.id===slot.classId)
  const dates=natural(slot,term)
  const hit=store.value.slots.find(other=>{
   if(other.id===slot.id)return false
   const otherClass=store.value.classes.find(value=>value.id===other.classId)
   const sameResource=other.roomId===slot.roomId||other.classId===slot.classId||Boolean(c&&otherClass?.teacher===c.teacher)
   return sameResource&&natural(other,term).some(a=>dates.some(b=>a.date===b.date&&a.start<b.end&&b.start<a.end))
  })
  if(hit)conflicts.push(slot.id+' / '+hit.id+' · 教室、教学班或任课教师冲突')
 }
 check.value={key:JSON.stringify(term),count:changed.length,conflicts,blocked:conflicts.length>0}
},false)}
function termSave(){return act('校历已保存',async()=>{
 const term=validTerm()
 required(check.value?.key===JSON.stringify(term),'请先预览自然日影响。')
 required(!check.value?.blocked,'校历涉及现有占用冲突。请先在课表调整受影响场次。')
 const changed=store.value.slots.filter(slot=>JSON.stringify(natural(slot,term))!==JSON.stringify(natural(slot)))
 const applied:Slot[]=[]
 try{
  for(const slot of changed)if(rooms.some(room=>room.id===slot.roomId)){await saveClassOccupancy(slot.id,natural(slot,term));applied.push(slot)}
  commit(s=>{s.term=term})
 }catch(error){
  for(const slot of applied.reverse())await saveClassOccupancy(slot.id,natural(slot))
  throw error
 }
})}
function validateSlot(v:Slot,others=store.value.slots){
 const c=store.value.classes.find(c=>c.id===v.classId)
 required(c&&roomOptions.value.includes(v.roomId)&&Number.isInteger(v.week)&&v.week>=1&&v.week<=store.value.term.weeks&&Number.isInteger(v.weekday)&&v.weekday>=1&&v.weekday<=7&&Number.isInteger(v.period)&&store.value.term.periods[v.period-1],'请核对教学班、教室、周次、星期和节次。')
 const slots=natural(v)
 const local=others.filter(o=>o.id!==v.id&&natural(o).some(a=>slots.some(b=>a.date===b.date&&a.start<b.end&&b.start<a.end))).flatMap(o=>{
  const other=store.value.classes.find(c=>c.id===o.classId)
  return o.classId===v.classId||other?.teacher===c?.teacher||o.roomId===v.roomId?[o.id+' · '+className(o.classId)+' · '+o.roomId]:[]
 })
 const conflicts=rooms.some(r=>r.id===v.roomId)?previewClassOccupancy(v.id,slots):{conflicts:[],blocked:false}
 return {slots,conflicts:[...local,...conflicts.conflicts],schedule:conflicts.conflicts,blocked:Boolean(local.length||conflicts.blocked)}
}
function schedulePreview(){return act('已预览课表占用',()=>{
 timing.value.id ||= newId('SLOT')
 const v=plainCopy(timing.value), preview=validateSlot(v)
 check.value={key:JSON.stringify(v),count:preview.slots.length,conflicts:preview.conflicts,blocked:preview.blocked}
},false)}
function scheduleSave(){return act('课表已保存',async()=>{
 const v=plainCopy(timing.value), preview=validateSlot(v)
 required(check.value?.key===JSON.stringify(v)&&JSON.stringify(check.value.conflicts)===JSON.stringify(preview.conflicts),'课表或占用已变化，请重新预览。')
 required(!preview.blocked,'存在课表或不可覆盖的空间冲突。')
 required(!preview.schedule.length||canOverride.value&&override.value&&reason.value.trim(),'覆盖预约须有授权并填写理由。')
 const old=store.value.slots.find(slot=>slot.id===v.id)
 if(rooms.some(r=>r.id===v.roomId))await saveClassOccupancy(v.id,preview.slots,{override:override.value&&canOverride.value,reason:reason.value.trim(),expected:preview.schedule})
 else if(old&&rooms.some(r=>r.id===old.roomId))await saveClassOccupancy(old.id,[])
 commit(s=>{s.slots=s.slots.filter(slot=>slot.id!==v.id);s.slots.push(v)})
 check.value=undefined
})}
function scheduleImport(apply:boolean){return act(apply?'课表批量导入完成':'课表批量预检通过',async()=>{
 const key=table.value
 const batch=csvLines().map(([classId,roomId,week,weekday,period])=>({id:newId('SLOT'),classId:classId||'',roomId:roomId||'',week:Number(week),weekday:Number(weekday),period:Number(period)}))
 required(batch.length,'请粘贴课表数据。')
 const validated=batch.map((slot,i)=>{
  try{const result=validateSlot(slot,[...store.value.slots,...batch.slice(0,i)]);required(!result.conflicts.length,'存在冲突 '+result.conflicts.join('、'));return result}
  catch(error){throw new Error('第 '+(i+1)+' 行：'+(error instanceof Error?error.message:String(error)))}
 })
 if(!apply){check.value={key,count:batch.length,conflicts:[],blocked:false};return}
 required(check.value?.key===key,'请先预检本次导入。')
 const applied:string[]=[]
 try{
  for(const [i,slot] of batch.entries())if(rooms.some(r=>r.id===slot.roomId)){await saveClassOccupancy(slot.id,validated[i]!.slots);applied.push(slot.id)}
  commit(s=>s.slots.push(...batch))
 }catch(error){
  for(const id of applied.reverse())await saveClassOccupancy(id,[])
  throw error
 }
 table.value='';check.value=undefined
},apply)}
function gradeErrors(rows=grade.value.rows){
 const c=selectedClass.value,w=gradeWeights.value
 if(!c||!w.length||Math.abs(w.reduce((sum,v)=>sum+v.weight,0)-100)>0.000001)throw new Error('请先配置总权重为 100% 的教学班。')
 return gradeRoster.value.flatMap((id,i)=>w.flatMap((v,j)=>typeof rows[id]?.[j]==='number'&&Number.isFinite(rows[id]![j])&&rows[id]![j]!>=0&&rows[id]![j]!<=100?[]:['第 '+(i+1)+' 行 '+v.name+' 应填 0–100 分']))
}
function gradeImport(){return act('导入预检通过，成绩已填入表格',()=>{
 const rows:Record<string,number[]>={}
 csvLines().forEach(([number,...scores],i)=>{
  const student=students.value.find(s=>s.number===number||s.id===number)
  if(!student||!gradeRoster.value.includes(student.id)||rows[student.id]||scores.length!==gradeWeights.value.length)throw new Error('第 '+(i+1)+' 行：名单重复、缺失或分项数不符。')
  rows[student.id]=scores.map(score=>score===''?NaN:Number(score))
 })
 const errors=gradeErrors(rows)
 required(!errors.length,errors.join('；'))
 grade.value.rows=rows
},false)}
function gradeSave(action:'草稿'|'发布'|'撤回'|'更正'){return act('成绩'+action+'已保存',()=>{
 const c=selectedClass.value
 if(!c)throw new Error('请选择教学班。')
 const errors=action==='撤回'?[]:gradeErrors()
 required(!errors.length,errors.join('；'))
 required(!['撤回','更正'].includes(action)||reason.value.trim(),'请填写撤回或更正原因。')
 commit(s=>{
  const old=s.grades.find(g=>g.classId===c.id)
  required(JSON.stringify(old||null)===grade.value.version,'成绩已由其他用户更新，请重新选择教学班。')
  required(action==='更正'||action==='撤回'?old?.published:!old?.published,'发布状态已变化，请刷新成绩。')
  const rows=plainCopy(grade.value.rows)
  const detail=action==='更正'?Object.keys(rows).filter(id=>String(rows[id])!==String(old?.rows[id])).map(id=>names(id)+' '+old?.rows[id]?.join('/')+' → '+rows[id]?.join('/')).join('；'):''
  required(action!=='更正'||detail,'请先修改至少一项分值。')
  const record=old||{id:newId('GRADE'),classId:c.id,published:false,weights:[],rows:{},history:[]}
  if(action!=='撤回'){record.rows=rows;record.weights=plainCopy(gradeWeights.value)}
  record.published=action==='发布'||action==='更正'
  record.history.push(history(action,reason.value.trim()+(detail?' · '+detail:'')))
  if(!old)s.grades.push(record)
 })
 if(action==='发布'||action==='更正')c.students.forEach(student=>notify(student,'成绩已更新',className(c.id),'/p/M11'))
 gradeLoad()
})}
function examRoster(){
 const c=allowedClasses.value.find(c=>c.id===exam.value.classId)
 exam.value.seats=(c?.students||[]).map((student,i)=>({student,seat:String(i+1)}))
}
function examSave(){return act('考试安排已保存',()=>{
 const v=plainCopy(exam.value)
 required(v.classId&&v.roomId&&v.start&&v.end&&v.start<v.end&&v.seats.length,'请核对考试场次、时间、考场及座位。')
 const roster=allowedClasses.value.find(c=>c.id===v.classId)?.students||[]
 required(v.seats.length===roster.length&&roster.every(id=>v.seats.some(seat=>seat.student===id)),'考试名单已变化，请刷新座位。')
 required(v.seats.every(s=>s.seat.trim())&&new Set(v.seats.map(s=>s.seat.trim())).size===v.seats.length,'每名学生须分配唯一座位。')
 commit(s=>{
  const hit=s.exams.find(e=>e.id!==v.id&&overlap(e.start,e.end,v.start,v.end)&&(e.roomId===v.roomId||e.seats.some(seat=>v.seats.some(n=>n.student===seat.student))))
  required(!hit,'考场或学生时间冲突：'+hit?.id)
  v.id ||=newId('EXAM')
  s.exams=s.exams.filter(e=>e.id!==v.id);s.exams.push(v)
 })
 if(v.published)v.seats.forEach(seat=>notify(seat.student,'考试安排',className(v.classId),'/p/M12'))
 exam.value=v
})}
function taskCreate(){return act('考勤任务已创建',()=>{
 const v=plainCopy(task.value)
 const c=allowedClasses.value.find(c=>c.id===v.classId)
 required(c&&v.start&&v.end&&v.start<v.end&&v.lessonStart&&v.lessonEnd&&v.lessonStart<v.lessonEnd,'请选择教学班并核对签到窗口及上课时段。')
 const id=newId('ATT')
 commit(s=>{
  required(!s.tasks.some(t=>t.classId===v.classId&&!t.closed&&overlap(t.start,t.end,v.start,v.end)),'该班已有重叠的签到任务。')
  s.tasks.unshift({...v,id,closed:false,records:{}})
 })
 c?.students.forEach(student=>notify(student,'签到任务',className(v.classId),'/p/M13'))
})}
function closeTask(id:string){return act('任务已关闭',()=>{
 commit(s=>{
  const t=s.tasks.find(t=>t.id===id)
  if(!t||t.closed||!allowedClasses.value.some(c=>c.id===t.classId))throw new Error('任务已关闭或不可用。')
  t.closed=true
  s.classes.find(c=>c.id===t.classId)?.students.forEach(student=>{
   if(!t.records[student]){const status=taskStatus(student,t,s);t.records[student]={status,history:[history(status,'关闭任务')]}}
  })
 })
})}
const attStatuses=['已签到','迟到','缺勤','请假','待核验']
function attendanceSave(){return act('考勤更正已留痕',()=>{
 const v=attendance.value
 required(reason.value.trim()&&attStatuses.includes(v.status),'请填写更正原因。')
 required(selectedTask.value&&allowedClasses.value.some(c=>c.id===selectedTask.value?.classId&&c.students.includes(v.student)),'请选择该教学班学生。')
 commit(s=>{
  const t=s.tasks.find(t=>t.id===v.task)
  if(!t)throw new Error('考勤任务已更新。')
  const old=t.records[v.student]
  t.records[v.student]={status:v.status,history:[...(old?.history||[]),history(v.status,'原状态 '+(old?.status||taskStatus(v.student,t,s))+' · '+reason.value.trim())]}
 })
})}
function dormSave(){return act('宿舍资源已保存',()=>{
 const v=plainCopy(dorm.value)
 required(v.id.trim()&&v.label.trim()&&dormSpaces.value.some(space=>space.id===v.space)&&Number.isInteger(v.capacity)&&v.capacity>=1&&v.capacity<=100,'请填写编号、名称、关联空间和 1–100 床位。')
 commit(s=>{
  required(!s.dorms.some(d=>d.id!==v.id&&d.space===v.space),'该空间已关联其他宿舍。')
  required(!s.placements.some(p=>p.room===v.id&&!p.end&&(!v.enabled||p.bed>v.capacity)),'存在受影响的在住学生，请先办理调宿或退宿。')
  const old=s.dorms.find(d=>d.id===v.id)
  if(old)Object.assign(old,v);else s.dorms.push(v)
 })
})}
function placementSave(){return act('住宿手续已办理',()=>{
 const v=plainCopy(placement.value)
 required(v.student&&v.start&&reason.value.trim(),'请选择学生、办理日期并填写原因。')
 commit(s=>{
  const old=s.placements.find(p=>p.student===v.student&&!p.end)
  required(v.action==='入住'?!old:old,'学生的在住状态已变化。')
  required(!old||v.start>=old.start,'办理日期早于原入住时间。')
  if(v.action!=='退宿'){
   const room=s.dorms.find(d=>d.id===v.room&&d.enabled)
   required(room&&Number.isInteger(v.bed)&&v.bed>=1&&v.bed<=room.capacity,'请选择有效床位。')
   required(!s.placements.some(p=>p!==old&&p.room===v.room&&p.bed===v.bed&&(!p.end||p.end>v.start)),'床位已占用。')
  }
  if(old){old.end=v.start;old.reason+=' · '+v.action+'：'+reason.value.trim()}
  if(v.action!=='退宿')s.placements.unshift({id:newId('BED'),student:v.student,room:v.room,bed:v.bed,start:v.start,reason:reason.value.trim()})
 })
 notify(v.student,'住宿信息已更新',v.action,'/p/M17')
})}
const fmt=(value:string)=>value.replace('T',' ').slice(0,16)
</script>

<template>
 <section class="ac-page" v-if="title[page]">
  <h1 v-if="!embedded">{{title[page]}}</h1>
  <p v-if="message" class="ac-status" :class="{error:failed}" :role="failed?'alert':'status'">{{message}}</p>

  <template v-if="page==='A03'">
   <div class="ac-card ac-actions"><label>搜索账号 <input v-model="query" placeholder="编号、姓名或范围"></label><button class="secondary" @click="accountEdit()">新建账号</button><button class="secondary" @click="importing=!importing">批量导入</button></div>
   <form v-if="importing" class="ac-card ac-form" @submit.prevent="importAccounts"><label>CSV 文本（编号、姓名、角色编码、范围）<textarea v-model="table" rows="3" required placeholder="20240103,李然,student,软件2401"/></label><button class="primary">导入账号</button></form>
   <div class="ac-card ac-scroll"><table><thead><tr><th>编号</th><th>姓名</th><th>角色及范围</th><th>状态</th><th>操作</th></tr></thead><tbody><tr v-for="a in store.accounts.filter(a=>matching(a.number,a.name,a.scope))" :key="a.id"><td>{{a.number}}</td><td>{{a.name}}</td><td>{{a.roles.map(r=>campusRoles[r]).join('、')}} · {{a.scope}}</td><td>{{a.enabled?'启用':'停用'}} {{a.forced?' · 待改密':''}}</td><td><button class="secondary" @click="accountEdit(a.id)">编辑</button></td></tr></tbody></table></div>
   <form class="ac-card ac-form" @submit.prevent="accountSave"><h2>{{account.id?'编辑账号':'新建账号'}}</h2><label>学号或工号<input v-model="account.number" required></label><label>姓名<input v-model="account.name" required></label><label>授权范围<input v-model="account.scope" required></label><fieldset><legend>账号身份</legend><label v-for="r in roles" :key="r" class="ac-check"><input type="checkbox" :value="r" v-model="account.roles">{{campusRoles[r]}}</label></fieldset><label class="ac-check"><input type="checkbox" v-model="account.enabled">启用</label><label class="ac-check"><input type="checkbox" v-model="account.forced">要求登录后改密</label><button class="primary">保存账号</button></form>
   <div class="ac-card"><h2>密码找回核验</h2><p v-if="!store.reset.length">暂无申请。</p><article v-for="r in store.reset" :key="r.id"><p>{{r.id}} · {{names(r.account)}} · {{r.status}} · {{r.key}}</p><button class="secondary" v-if="r.status==='待核验'" @click="approveReset(r.id)">已核实身份，发放核验码</button><p v-if="r.status==='已核验'">核验码 {{r.code}} · 请通过已核实的联系方式告知申请人</p></article></div>
  </template>

  <form v-else-if="page==='A04'" class="ac-card ac-form" @submit.prevent="permissionSave">
   <label>角色<select v-model="permission.role" @change="permissionLoad"><option v-for="r in roles" :key="r" :value="r">{{campusRoles[r]}}</option></select></label>
   <label>授权范围<input v-model="permission.scope" required></label>
   <label>可访问页面编码<textarea v-model="permission.pages" rows="6"></textarea></label>
   <label class="ac-check"><input type="checkbox" v-model="permission.override">允许覆盖预约进行调课</label>
   <button class="primary">保存角色权限</button>
  </form>

  <template v-else-if="page==='A05'">
   <div class="ac-card ac-grid"><div><h2>学院</h2><div class="ac-actions"><button class="secondary" @click="tree=''">全部</button><button class="secondary" v-for="college in new Set(store.groups.map(g=>g.college))" :key="college" @click="tree=college">{{college}}</button></div></div><div><h2>专业与班级</h2><p v-for="g in store.groups.filter(g=>!tree||g.college===tree)" :key="g.id"><button class="secondary" @click="group=plainCopy(g)">{{g.major}} / {{g.year}} / {{g.id}}</button> · {{names(g.counselor)||'待配置'}} · {{students.filter(s=>s.scope===g.id).length}} 人</p></div></div>
   <form class="ac-card ac-form" @submit.prevent="groupSave"><h2>添加或编辑组织关系</h2><label>学院<input v-model="group.college" required></label><label>专业<input v-model="group.major" required></label><label>年级<input v-model="group.year" required placeholder="2024"></label><label>班级<input v-model="group.id" required></label><label>辅导员<select v-model="group.counselor"><option value="">未配置</option><option v-for="a in counselors" :key="a.id" :value="a.id">{{a.name}}</option></select></label><button class="primary">保存组织关系</button></form>
  </template>

  <form v-else-if="page==='A07'" class="ac-card ac-form" @submit.prevent="termSave">
   <label>当前学期<input v-model="plan.name" required></label><label>开学日<input type="date" v-model="plan.start" required></label><label>教学周数<input type="number" min="1" max="30" v-model.number="plan.weeks" required></label>
   <h2>每日节次</h2><div class="ac-actions" v-for="(p,i) in plan.periods" :key="i"><label>节次名称<input v-model="p.name" required></label><label>开始<input type="time" v-model="p.start" step="300" required></label><label>结束<input type="time" v-model="p.end" step="300" required></label><button class="secondary" type="button" @click="plan.periods.splice(i,1)">删除</button></div><button class="secondary" type="button" @click="plan.periods.push({name:'',start:'',end:''})">添加节次</button>
   <h2>调休与停课</h2><div class="ac-actions" aria-label="自然月"><button class="secondary" v-for="date in calendarDays" :key="date" type="button" @click="change.date=date;change.kind=plan.changes[date]?.kind||'休';change.source=plan.changes[date]?.source||''">{{date.slice(8)}}{{plan.changes[date]?.kind}}</button></div>
   <div class="ac-actions"><label>自然日<input type="date" v-model="change.date"></label><label>日历类型<select v-model="change.kind"><option>休</option><option>班</option><option>补</option></select></label><label v-if="change.kind!=='休'">原教学日<input type="date" v-model="change.source"></label><button type="button" class="secondary" @click="setMapping">应用映射</button></div>
   <div class="ac-actions" v-for="(mapping,date) in plan.changes" :key="date">{{date}} · {{mapping.kind}} {{mapping.source}}<button class="secondary" type="button" @click="delete plan.changes[date]">移除</button></div>
   <div class="ac-actions"><button class="secondary" type="button" @click="termPreview">预览影响</button><button class="primary" :disabled="busy">保存校历</button><RouterLink to="/p/A13">课表管理</RouterLink></div><div v-if="check"><p>受影响课表 {{check.count}} 条</p><p v-for="conflict in check.conflicts" :key="conflict">{{conflict}}</p></div>
  </form>

  <template v-else-if="page==='A11'">
   <div class="ac-card ac-actions"><label>搜索课程 <input v-model="query"></label><button class="secondary" @click="course={id:'',name:'',credits:3,description:''}">添加课程</button></div>
   <div class="ac-card ac-scroll"><table><thead><tr><th>编号</th><th>课程</th><th>学分</th><th>操作</th></tr></thead><tbody><tr v-for="c in store.courses.filter(c=>matching(c.id,c.name))" :key="c.id"><td>{{c.id}}</td><td>{{c.name}}</td><td>{{c.credits}}</td><td><button class="secondary" @click="course=plainCopy(c)">编辑</button></td></tr></tbody></table></div>
   <form class="ac-card ac-form" @submit.prevent="courseSave"><label>课程编号<input v-model="course.id" required></label><label>名称<input v-model="course.name" required></label><label>学分<input type="number" min=".1" step=".1" v-model.number="course.credits" required></label><label>课程说明<textarea v-model="course.description" rows="3"></textarea></label><button class="primary">保存课程</button></form>
  </template>

  <template v-else-if="page==='A12'">
   <div class="ac-card"><div class="ac-actions"><label>筛选教学班 <input v-model="query"></label><button class="secondary" @click="classroom={id:'',course:'',teacher:'',students:[],weights:[{name:'总评',weight:100}]}">新建教学班</button></div><p v-for="c in allowedClasses.filter(c=>matching(c.id,courses(c.course)))" :key="c.id"><button class="secondary" @click="classroom=plainCopy(c)">{{c.id}} · {{courses(c.course)}}</button> · {{names(c.teacher)}} · {{c.students.length}} 人</p></div>
   <form class="ac-card ac-form" @submit.prevent="classSave"><p>{{store.term.name}}</p><label>教学班编号<input v-model="classroom.id" required></label><label>课程<select v-model="classroom.course" required><option value="">选择课程</option><option v-for="c in store.courses" :key="c.id" :value="c.id">{{c.name}}</option></select></label><label>任课教师<select v-model="classroom.teacher" required><option value="">选择教师</option><option v-for="a in teachers" :key="a.id" :value="a.id">{{a.name}}</option></select></label>
    <fieldset><legend>学生名单</legend><label v-for="a in students" :key="a.id" class="ac-check"><input type="checkbox" :value="a.id" v-model="classroom.students">{{a.number}} · {{a.name}}</label></fieldset>
    <h2>成绩分项</h2><div class="ac-actions" v-for="(w,i) in classroom.weights" :key="i"><label>分项名称<input v-model="w.name" required></label><label>权重（%）<input type="number" min=".01" max="100" step=".01" v-model.number="w.weight" required></label><button class="secondary" type="button" @click="classroom.weights.splice(i,1)">删除</button></div><p>权重合计 {{classroom.weights.reduce((sum,w)=>sum+(Number(w.weight)||0),0)}}%</p><div class="ac-actions"><button type="button" class="secondary" @click="classroom.weights.push({name:'',weight:0})">添加分项</button><button class="primary">保存教学班</button></div>
   </form>
  </template>

  <template v-else-if="page==='A13'">
   <div class="ac-card"><div class="ac-actions"><label>筛选课表 <input v-model="query"></label><button class="secondary" @click="timing={id:'',classId:'',roomId:'',week:12,weekday:3,period:1};check=undefined">添加排课</button><button class="secondary" @click="importing=!importing;check=undefined">批量导入</button></div><p v-for="slot in store.slots.filter(s=>matching(className(s.classId),s.roomId,s.week))" :key="slot.id"><button class="secondary" @click="timing=plainCopy(slot);check=undefined">{{className(slot.classId)}} · {{slot.roomId}}</button> · 第 {{slot.week}} 周 / 星期{{slot.weekday}} / {{store.term.periods[slot.period-1]?.name}}</p></div>
   <div v-if="importing" class="ac-card ac-form"><label>CSV 文本（教学班编号、教室、周次、星期、节次序号）<textarea v-model="table" rows="3" placeholder="SE301-01,T3-204,13,3,1"/></label><div class="ac-actions"><button class="secondary" @click="scheduleImport(false)">导入预检</button><button class="primary" @click="scheduleImport(true)">导入课表</button></div></div>
   <form class="ac-card ac-form" @submit.prevent="scheduleSave"><label>教学班<select v-model="timing.classId" required><option value="">选择教学班</option><option v-for="c in allowedClasses" :key="c.id" :value="c.id">{{c.id}} · {{className(c.id)}}</option></select></label>
    <label>教室<select v-model="timing.roomId" required><option value="">选择教室</option><optgroup v-for="[label, options] in roomGroups" :key="label" :label="label"><option v-for="r in options" :key="r.id" :value="r.id">{{r.name}}</option></optgroup></select></label>
    <div class="ac-actions"><label>教学周<input type="number" min="1" :max="store.term.weeks" v-model.number="timing.week" required></label><label>星期<input type="number" min="1" max="7" v-model.number="timing.weekday" required></label><label>节次<select v-model.number="timing.period"><option v-for="(period,i) in store.term.periods" :key="i" :value="i+1">{{period.name}}</option></select></label></div>
    <div v-if="check&&check.key===JSON.stringify(timing)"><p>自然日占用 {{check.count}} 段</p><p v-for="s in natural(timing)" :key="s.date">{{s.date}} · {{store.term.periods[timing.period-1]?.start}}–{{store.term.periods[timing.period-1]?.end}} · {{s.roomId}}</p><p v-for="conflict in check.conflicts" :key="conflict">{{conflict}}</p></div>
    <label v-if="canOverride" class="ac-check"><input type="checkbox" v-model="override">按权限覆盖预约</label><label v-if="override">覆盖原因<textarea v-model="reason" rows="2"></textarea></label>
    <div class="ac-actions"><button type="button" class="secondary" @click="schedulePreview">预览排课</button><button class="primary" :disabled="busy">保存排课</button></div>
   </form>
  </template>

  <template v-else-if="page==='A14'">
   <div class="ac-card ac-actions"><label>教学班<select v-model="grade.classId"><option value="">选择教学班</option><option v-for="c in allowedClasses" :key="c.id" :value="c.id">{{c.id}} · {{className(c.id)}}</option></select></label><span class="ac-pill">{{selectedGrade?.published?'已发布':selectedGrade?'草稿':'待录入'}}</span><button class="secondary" @click="importing=!importing">导入分项成绩</button></div>
   <div v-if="importing" class="ac-card ac-form"><label>CSV 文本（学号、按教学班分项顺序排列的成绩）<textarea v-model="table" rows="3"></textarea></label><button class="secondary" @click="gradeImport">导入并预检</button></div>
   <div v-if="selectedClass" class="ac-card ac-scroll"><table><thead><tr><th>学生</th><th v-for="w in gradeWeights" :key="w.name">{{w.name}} {{w.weight}}%</th><th v-if="selectedGrade?.published">当前发布值</th></tr></thead><tbody><tr v-for="s in gradeRoster" :key="s"><th>{{names(s)}}</th><td v-for="(w,i) in gradeWeights" :key="w.name"><input v-if="grade.rows[s]" type="number" min="0" max="100" step=".01" v-model.number="grade.rows[s]![i]" :aria-label="names(s)+' '+w.name"></td><td v-if="selectedGrade?.published">{{selectedGrade.rows[s]?.join(' / ')}}</td></tr></tbody></table></div>
   <div v-if="selectedClass" class="ac-card ac-form"><label v-if="selectedGrade?.published">更正或撤回原因<textarea v-model="reason" rows="2"></textarea></label><div class="ac-actions"><button class="secondary" @click="act('成绩预检通过',()=>{const errors=gradeErrors();required(!errors.length,errors.join('；'))},false)">预检成绩</button><template v-if="selectedGrade?.published"><button class="secondary" @click="gradeSave('撤回')">撤回发布</button><button class="primary" @click="gradeSave('更正')">保存更正</button></template><template v-else><button class="secondary" @click="gradeSave('草稿')">保存草稿</button><button class="primary" @click="gradeSave('发布')">发布成绩</button></template></div><div v-if="selectedGrade?.history.length"><h2>发布与更正历史</h2><p v-for="(h,i) in selectedGrade.history" :key="i">{{h.status}} · {{h.actor}} · {{fmt(h.at)}} {{h.reason}}</p></div></div>
  </template>

  <template v-else-if="page==='A15'">
   <div class="ac-card"><button class="secondary" @click="exam={id:'',classId:'',roomId:'',start:'',end:'',note:'',published:true,seats:[]}">添加考试</button><p v-for="e in store.exams" :key="e.id"><button class="secondary" @click="exam={...plainCopy(e),published:e.published!==false}">{{className(e.classId)}} · {{e.roomId}}</button> · {{fmt(e.start)}} · {{e.published!==false?'已发布':'草稿'}}</p></div>
   <form class="ac-card ac-form" @submit.prevent="examSave"><label>教学班<select v-model="exam.classId" required @change="examRoster"><option value="">选择教学班</option><option v-for="c in allowedClasses" :key="c.id" :value="c.id">{{c.id}} · {{className(c.id)}}</option></select></label><label>考场<select v-model="exam.roomId" required><option value="">选择考场</option><optgroup v-for="[label, options] in roomGroups" :key="label" :label="label"><option v-for="r in options" :key="r.id" :value="r.id">{{r.name}}</option></optgroup></select></label><label>开始<input type="datetime-local" v-model="exam.start" required></label><label>结束<input type="datetime-local" v-model="exam.end" required></label><button type="button" class="secondary" @click="examRoster">重新生成座次</button><label v-for="seat in exam.seats" :key="seat.student">{{names(seat.student)}} 的座位<input v-model="seat.seat" required></label><label>考试说明<textarea v-model="exam.note" rows="2"></textarea></label><label class="ac-check"><input type="checkbox" v-model="exam.published">发布给学生</label><button class="primary">校验并保存考试</button></form>
  </template>

  <template v-else-if="page==='A16'">
   <form class="ac-card ac-form" @submit.prevent="taskCreate"><h2>创建限时签到</h2><label>教学班<select v-model="task.classId" required><option value="">选择教学班</option><option v-for="c in allowedClasses" :key="c.id" :value="c.id">{{c.id}} · {{className(c.id)}}</option></select></label><label>签到开始<input type="datetime-local" v-model="task.start" required></label><label>签到截止<input type="datetime-local" v-model="task.end" required></label><label>上课开始<input type="datetime-local" v-model="task.lessonStart" required></label><label>上课结束<input type="datetime-local" v-model="task.lessonEnd" required></label><button class="primary">创建签到任务</button></form>
   <div class="ac-card"><h2>考勤任务</h2><p v-if="!relevantTasks.length">暂无任务。</p><div v-for="t in relevantTasks" :key="t.id"><p>{{className(t.classId)}} · {{fmt(t.start)}} – {{fmt(t.end)}} · {{t.closed?'已关闭':t.end<=localNow()?'已截止':'开放'}}</p><div class="ac-actions"><RouterLink :to="'/p/A17?id='+t.id">查看考勤记录</RouterLink><button v-if="!t.closed" class="secondary" @click="closeTask(t.id)">关闭任务</button></div></div></div>
  </template>

  <template v-else-if="page==='A17'">
   <div class="ac-card ac-actions"><label>考勤任务<select v-model="attendance.task"><option value="">选择任务</option><option v-for="t in relevantTasks" :key="t.id" :value="t.id">{{className(t.classId)}} · {{fmt(t.start)}}</option></select></label><label>搜索学生或状态 <input v-model="query"></label></div>
   <div v-if="selectedTask" class="ac-card ac-scroll"><table><thead><tr><th>学生</th><th>状态</th><th>变更记录</th><th>操作</th></tr></thead><tbody><tr v-for="s in (allowedClasses.find(c=>c.id===selectedTask?.classId)?.students||[]).filter(student=>matching(names(student),selectedTask?.records[student]?.status||taskStatus(student,selectedTask!)))" :key="s"><td>{{names(s)}}</td><td>{{selectedTask.records[s]?.status||taskStatus(s,selectedTask)}}</td><td><p v-for="(h,i) in selectedTask.records[s]?.history" :key="i">{{h.status}} · {{h.actor}} · {{fmt(h.at)}} {{h.reason}}</p></td><td><button class="secondary" @click="attendance.student=s;attendance.status='已签到'">更正</button></td></tr></tbody></table><button class="secondary" @click="downloadCsv('考勤记录',[['学生','状态'],...(allowedClasses.find(c=>c.id===selectedTask?.classId)?.students||[]).map(s=>[names(s),selectedTask?.records[s]?.status||taskStatus(s,selectedTask!)])])">导出记录</button></div>
   <form v-if="selectedTask&&attendance.student" class="ac-card ac-form" @submit.prevent="attendanceSave"><h2>{{names(attendance.student)}}的考勤更正</h2><label>状态<select v-model="attendance.status"><option v-for="s in attStatuses" :key="s">{{s}}</option></select></label><label>更正原因<textarea v-model="reason" required rows="2"></textarea></label><button class="primary">保存更正</button></form>
  </template>

  <template v-else-if="page==='A20'">
   <div class="ac-card"><button class="secondary" @click="dorm={id:'',label:'',space:'',capacity:4,enabled:true}">添加宿舍</button><p v-for="d in store.dorms" :key="d.id"><button class="secondary" @click="dorm={...plainCopy(d),space:d.space||d.id}">{{d.label}}</button> · {{store.placements.filter(p=>p.room===d.id&&!p.end).length}} / {{d.capacity}} 床 · {{d.enabled?'启用':'停用'}}</p></div>
   <form class="ac-card ac-form" @submit.prevent="dormSave"><label>宿舍编号<input v-model="dorm.id" required></label><label>宿舍名称<input v-model="dorm.label" required></label><label>关联空间<select v-model="dorm.space" required><option value="">请选择空间</option><option v-for="space in dormSpaces" :key="space.id" :value="space.id">{{space.name}} · {{space.id}}</option></select></label><label>床位容量<input type="number" min="1" max="100" v-model.number="dorm.capacity" required></label><label class="ac-check"><input type="checkbox" v-model="dorm.enabled">启用</label><button class="primary">保存宿舍资源</button></form>
  </template>

  <template v-else-if="page==='A21'">
   <form class="ac-card ac-form" @submit.prevent="placementSave"><label>办理类型<select v-model="placement.action"><option>入住</option><option>调宿</option><option>退宿</option></select></label><label>学生<select v-model="placement.student" required><option value="">选择学生</option><option v-for="a in students" :key="a.id" :value="a.id">{{a.name}} · {{a.number}}</option></select></label><template v-if="placement.action!=='退宿'"><label>宿舍<select v-model="placement.room" required><option value="">选择宿舍</option><option v-for="r in store.dorms.filter(d=>d.enabled)" :key="r.id" :value="r.id">{{r.label}}</option></select></label><label>床位<select v-model.number="placement.bed"><option v-for="bed in store.dorms.find(d=>d.id===placement.room)?.capacity||0" :key="bed" :value="bed">{{bed}} 床 {{store.placements.some(p=>p.room===placement.room&&p.bed===bed&&!p.end)?'· 已占用':''}}</option></select></label></template><label>生效日期<input type="date" required v-model="placement.start"></label><label>办理原因<textarea required v-model="reason" rows="2"></textarea></label><button class="primary">确认办理</button></form>
   <div class="ac-card ac-scroll"><h2>住宿历史</h2><label>搜索学生、宿舍或状态 <input v-model="query"></label><table><thead><tr><th>学生</th><th>宿舍及床位</th><th>起止日期</th><th>办理原因</th></tr></thead><tbody><tr v-for="p in store.placements.filter(v=>matching(names(v.student),v.room,v.bed,v.end?'已退宿':'在住'))" :key="p.id"><td>{{names(p.student)}}</td><td>{{store.dorms.find(d=>d.id===p.room)?.label||p.room}} · {{p.bed}} 床</td><td>{{p.start}} – {{p.end||'在住'}}</td><td>{{p.reason}}</td></tr></tbody></table></div>
  </template>
 </section>
</template>
