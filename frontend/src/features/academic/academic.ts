import { ref } from 'vue'
import { audit, identity, notify, signIn, type Role } from '../../platform'
import type { EventItem } from '../../services/types'

export type Account = { id:string; number:string; name:string; roles:Role[]; scope:string; enabled:boolean; password:string; forced:boolean; revision:number }
export type Course = { id:string; name:string; credits:number; description:string }
export type Class = { id:string; course:string; teacher:string; students:string[]; weights:{name:string;weight:number}[] }
export type Slot = { id:string; classId:string; roomId:string; week:number; weekday:number; period:number }
export type LeaveStatus = '待审批'|'已通过'|'已驳回'|'已撤回'|'待销假确认'|'已销假'
export type History = { status:string; actor:string; at:string; reason:string }
export type Leave = { id:string; student:string; group:string; approver:string; start:string; end:string; reason:string; phone:string; file?:{name:string;data:string}; status:LeaveStatus; history:History[]; reminded?:boolean }
export type Exam = {id:string;classId:string;roomId:string;start:string;end:string;seats:{student:string;seat:string}[];note:string;published?:boolean}
export type Task = {id:string;classId:string;start:string;end:string;lessonStart:string;lessonEnd:string;closed:boolean;records:Record<string,{status:string;history:History[]}>}
export type Dorm = {id:string;label:string;capacity:number;enabled:boolean;space?:string}
export type Placement = {id:string;student:string;room:string;bed:number;start:string;end?:string;reason:string}
export type Grade = {id:string;classId:string;published:boolean;weights:Class['weights'];rows:Record<string,number[]>;history:History[]}
export type Reset = {id:string;account:string;key:string;code:string;expires:number;status:'待核验'|'已核验'|'已完成';attempts:number}
export const people: Account[] = ([
 ['student-01','20240101','林予安','student','软件2401'],['student-02','20240102','江思妍','student','软件2401'],
 ['teacher-01','T001','周明','teacher','软件工程'],['counselor-01','C001','陈清','counselor','软件2401'],
 ['academic-01','A001','方宁','academic','计算机学院'],['logistics-01','L001','沈川','logistics','第三教学楼'],
 ['technician-01','R001','郑远','technician','第三教学楼'],['operator-01','O001','顾言','operator','第三教学楼'],
 ['admin-01','S001','许知行','admin','全校'],
] as [string,string,string,Role,string][]).map(([id,number,name,role,scope])=>({id,number,name,roles:[role],scope,enabled:true,password:'Campus123',forced:false,revision:0}))
const weights=[{name:'平时成绩',weight:40},{name:'期末考试',weight:60}]
export const sample = {
 accounts:people, reset:[] as Reset[],
 roles:{} as Partial<Record<Role,{pages:string[];scope:string;override:boolean}>>,
 groups:[{id:'软件2401',college:'计算机学院',major:'软件工程',year:'2024',counselor:'counselor-01'}],
 term:{name:'2026–2027 学年第一学期',start:'2026-09-07',weeks:18,periods:[{name:'第 1–2 节',start:'08:00',end:'09:40'},{name:'第 3–4 节',start:'10:00',end:'11:40'},{name:'第 5–6 节',start:'14:00',end:'15:40'},{name:'第 7–8 节',start:'16:00',end:'17:40'}],changes:{} as Record<string,{kind:'休'|'班'|'补';source:string}>},
 courses:[{id:'SE301',name:'软件工程',credits:3,description:'软件开发过程、需求分析与团队实践。'},{id:'EE202',name:'企业级应用开发',credits:3,description:'企业应用分层设计与集成实践。'}] as Course[],
 classes:[{id:'SE301-01',course:'SE301',teacher:'teacher-01',students:['student-01','student-02'],weights:structuredClone(weights)},{id:'EE202-01',course:'EE202',teacher:'teacher-01',students:['student-01','student-02'],weights:structuredClone(weights)}] as Class[],
 slots:[{id:'slot-demo',classId:'SE301-01',roomId:'T3-201',week:12,weekday:3,period:3},{id:'slot-demo-2',classId:'EE202-01',roomId:'T3-206',week:12,weekday:5,period:1}] as Slot[],
 grades:[{id:'grade-demo',classId:'SE301-01',published:true,weights:structuredClone(weights),rows:{'student-01':[92,88],'student-02':[86,90]},history:[{status:'已发布',actor:'方宁',at:'2026-11-21T10:00:00+08:00',reason:''}]}] as Grade[],
 exams:[{id:'EX-01',classId:'SE301-01',roomId:'T3-201',start:'2026-12-23T09:00',end:'2026-12-23T11:00',seats:[{student:'student-01',seat:'12'},{student:'student-02',seat:'13'}],note:'请提前 20 分钟到场并携带学生证。'}] as Exam[],
 leaves:[] as Leave[], tasks:[] as Task[],
 dorms:[{id:'D1-306',label:'一号宿舍楼 306',capacity:4,enabled:true}] as Dorm[],
 placements:[{id:'placement-01',student:'student-01',room:'D1-306',bed:2,start:'2026-09-07',reason:'新生入住'}] as Placement[],
 profiles:{} as Record<string,{phone:string;email:string;messages:boolean;avatar?:string}>,
}
export const storageKey='cadence.academic.v1'
export function load() {
 try { return {...structuredClone(sample),...JSON.parse(localStorage.getItem(storageKey) || '{}')} as typeof sample }
 catch { return structuredClone(sample) }
}
export const store=ref(load())
export function lockAcademic<T>(operation:()=>T|Promise<T>) {
 return navigator.locks.request(storageKey,()=>{store.value=load();return operation()})
}
export function commit(fn:(next:typeof sample)=>void) {
 const next=load()
 fn(next)
 localStorage.setItem(storageKey,JSON.stringify(next))
 store.value=next
}
window.addEventListener('storage',event=>{if(event.key===storageKey)store.value=load()})
export const newId=(prefix:string)=>prefix+'-'+crypto.randomUUID().slice(0,8).toUpperCase()
export const history=(status:string,reason=''):History=>({status,actor:identity.value.name,at:new Date().toISOString(),reason})
export const overlap=(a:string,b:string,c:string,d:string)=>a<d && c<b
export const timeMinutes=(v:string)=>Number(v.slice(0,2))*60+Number(v.slice(3))
export const campusInstant=(v:string)=>Date.parse(v+'+08:00')
export const localNow=()=>new Date(Date.now()+8*3600000).toISOString().slice(0,16)
export function addDays(value:string,days:number) {
 const date=new Date(value+'T00:00:00Z')
 date.setUTCDate(date.getUTCDate()+days)
 return date.toISOString().slice(0,10)
}
export function naturalDates(term:typeof sample.term,week:number,weekday:number) {
 const source=addDays(term.start,(week-1)*7+weekday-1)
 return [source,...Object.keys(term.changes)].filter((date,i,all)=>all.indexOf(date)===i && (term.changes[date] ? term.changes[date].kind!=='休' && term.changes[date].source===source : date===source))
}
export function accountGate(): 'disabled'|'password'|'' {
 const account=store.value.accounts.find(a=>a.id===identity.value.id)
 if(!account)return ''
 if(!account.enabled || !account.roles.includes(identity.value.role))return 'disabled'
 const current=sessionStorage.getItem('cadence.accountRevision.'+account.id)
 if((current===null?0:Number(current))!==account.revision)return 'disabled'
 return account.forced?'password':''
}
export const names=(id:string)=>store.value.accounts.find(a=>a.id===id)?.name || id
export const courses=(id:string)=>store.value.courses.find(c=>c.id===id)?.name || id
export const className=(id:string)=>{const c=store.value.classes.find(c=>c.id===id);return c?courses(c.course):id}

export function pageAccess(page:string,role:Role) {
 const saved=store.value.roles[role]
 return saved ? (['A01','M01','M02','M38','M39','M40','A40'].includes(page) || saved.pages.includes(page)) : undefined
}
export function activate(a:Account,role:Role) {
 if (!a.enabled || !a.roles.includes(role)) throw new Error('账号已停用或身份未授权。')
 signIn(role)
 identity.value={id:a.id,name:a.name,role,scope:a.scope}
 sessionStorage.setItem('cadence.accountRevision.'+a.id,String(a.revision))
 sessionStorage.setItem('cadence.accountId',a.id)
 sessionStorage.setItem('cadence.identity',JSON.stringify(identity.value))
}
export function resolveLeave(next:typeof sample, id:string, from:LeaveStatus, to:LeaveStatus, reason:string) {
 const transitions: Partial<Record<LeaveStatus,LeaveStatus[]>>={'待审批':['已通过','已驳回','已撤回'],'已通过':['待销假确认'],'待销假确认':['已销假']}
 if(!transitions[from]?.includes(to))throw new Error('当前状态无法办理此操作。')
 const item=next.leaves.find(v=>v.id===id)
 if(!item || item.status!==from) throw new Error('申请状态已更新，请刷新详情。')
 const personal=['已撤回','待销假确认'].includes(to)
 if(personal ? item.student!==identity.value.id : item.approver!==identity.value.id && identity.value.role!=='admin') throw new Error('无权处理该申请。')
 if(to==='已驳回'&&!reason.trim())throw new Error('请填写驳回原因。')
 item.status=to
 item.history.push(history(to,reason))
 if(to==='已通过') next.tasks.forEach(task=>{
  const c=next.classes.find(v=>v.id===task.classId)
  if(!c?.students.includes(item.student) || !overlap(task.lessonStart,task.lessonEnd,item.start,item.end))return
  const status=item.start<=task.lessonStart && item.end>=task.lessonEnd?'请假':'待核验'
  task.records[item.student]={status,history:[...(task.records[item.student]?.history||[]),history(status,item.id)]}
 })
 return item
}
export function changeLeave(id:string,from:LeaveStatus,to:LeaveStatus,reason='') {
 let item:Leave|undefined
 commit(next=>{item=resolveLeave(next,id,from,to,reason)})
 if(item){
  const personal=['已撤回','待销假确认'].includes(to)
  notify(personal?item.approver:item.student,'请假 · '+to,item.reason,'/p/'+(personal?'A19':'M16')+'?id='+id)
  audit('请假 '+to,id)
 }
}
export function taskStatus(student:string,task:Task,next=store.value) {
 const leave=next.leaves.find(l=>l.student===student&&['已通过','待销假确认','已销假'].includes(l.status)&&overlap(l.start,l.end,task.lessonStart,task.lessonEnd))
 if(leave)return leave.start<=task.lessonStart && leave.end>=task.lessonEnd?'请假':'待核验'
 return task.closed || task.end<=localNow()?'缺勤':'待签到'
}
export function visibleClasses() {
 const role=identity.value.role,id=identity.value.id
 return store.value.classes.filter(c=>role==='student'?c.students.includes(id):role==='teacher'?c.teacher===id:true)
}
export const leaveStatuses:LeaveStatus[]=['待审批','已通过','已驳回','已撤回','待销假确认','已销假']
export function downloadCsv(name:string,rows:(string|number)[][]) {
 const file = new Blob(['\ufeff'+rows.map(row=>row.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n')],{type:'text/csv;charset=utf-8'})
 const link=document.createElement('a')
 link.href=URL.createObjectURL(file)
 link.download=name+'.csv'
 link.click()
 setTimeout(()=>URL.revokeObjectURL(link.href),1000)
}


export function getHomeSchedule(date:string, roomLabel:(id:string)=>string=(id)=>id) {
 const term=store.value.term
 const naturalWeek=Math.floor((Date.parse(date)-Date.parse(term.start))/604800000)+1
 const classes=visibleClasses()
 const events:EventItem[]=store.value.slots.filter(slot=>classes.some(c=>c.id===slot.classId)&&naturalDates(term,slot.week,slot.weekday).includes(date)).flatMap(slot=>{
  const period=term.periods[slot.period-1]
  return period?[{id:slot.id,title:className(slot.classId),location:roomLabel(slot.roomId),start:timeMinutes(period.start),end:timeMinutes(period.end),type:'课程'}]:[]
 })
 return {week:naturalWeek>=1&&naturalWeek<=term.weeks?naturalWeek:0,events:events.sort((a,b)=>a.start-b.start)}
}
