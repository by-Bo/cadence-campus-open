import { ref } from 'vue'
import { clearAccessToken } from './services/api'
export const campusRoles = {
  student: '学生', teacher: '任课教师', counselor: '辅导员', academic: '教务管理员',
  logistics: '后勤管理员', technician: '维修人员', operator: '资源与活动运营', admin: '系统管理员',
} as const
export type Role = keyof typeof campusRoles
export type ClientMode = 'web' | 'mobile'
const CLIENT_MODE_KEY = 'cadence.clientMode'
const savedClient = localStorage.getItem(CLIENT_MODE_KEY)
export const clientMode = ref<ClientMode>(
  savedClient === 'mobile' || savedClient === 'web'
    ? savedClient
    : (window.matchMedia('(max-width: 720px)').matches ? 'mobile' : 'web'),
)
export function setClientMode(mode: ClientMode) {
  clientMode.value = mode
  localStorage.setItem(CLIENT_MODE_KEY, mode)
}
const names: Record<Role, [string,string]> = {
  student:['林予安','软件2401'], teacher:['周明','软件工程'], counselor:['陈清','软件2401'], academic:['方宁','计算机学院'],
  logistics:['沈川','第三教学楼'], technician:['郑远','第三教学楼'], operator:['顾言','第三教学楼'],admin:['许知行','全校'],
}
export function readLocal<T>(key: string, fallback: T): T {
  const value = localStorage.getItem(key)
  return value ? JSON.parse(value) as T : fallback
}
function persona(role: Role) { return { id: role+'-01', name:names[role][0], role, scope:names[role][1] } }
const initialRole = sessionStorage.getItem('cadence.role') as Role
export const identity = ref(JSON.parse(sessionStorage.getItem('cadence.identity')??'null') as ReturnType<typeof persona> | null ?? persona(initialRole && initialRole in campusRoles ? initialRole : 'student'))
export const signedIn = ref(sessionStorage.getItem('cadence.auth') === 'in')
export function setIdentity(role: Role) {
  if (!(role in campusRoles)) return
  clearAccessToken()
  sessionStorage.removeItem('cadence.identity')
  identity.value = persona(role)
  sessionStorage.setItem('cadence.role',role)
  sessionStorage.removeItem('cadence.v1.intent')
}
export function signIn(role: Role) { setIdentity(role); signedIn.value=true; sessionStorage.setItem('cadence.auth','in') }
export function signOut() { clearAccessToken(); signedIn.value=false; sessionStorage.setItem('cadence.auth','out'); sessionStorage.removeItem('cadence.identity'); sessionStorage.removeItem('cadence.accountId'); sessionStorage.removeItem('cadence.v1.intent') }
export interface Message {id:string;toRole:string;title:string;body:string;path:string;at:string;read:boolean}
export interface Log {id:string;actor:string;action:string;detail:string;at:string}
const mk='cadence.messages', lk='cadence.logs'
export const messages=ref(readLocal<Message[]>(mk,[]))
export const logs=ref(readLocal<Log[]>(lk,[]))
export function notify(toRole:string,title:string,body:string,path:string) {
  messages.value=[{id:crypto.randomUUID(),toRole,title,body,path,at:new Date().toISOString(),read:false},...readLocal<Message[]>(mk,[])]
  localStorage.setItem(mk,JSON.stringify(messages.value))
}
export function markRead(id:string) {
  messages.value=readLocal<Message[]>(mk,[]).map(m=>m.id===id && (m.toRole===identity.value.role || m.toRole===identity.value.id || m.toRole==='all')?{...m,read:true}:m)
  localStorage.setItem(mk,JSON.stringify(messages.value))
}
export function audit(action:string,detail:string) {
  logs.value=[{id:crypto.randomUUID(),actor:identity.value.name,action,detail,at:new Date().toISOString()},...readLocal<Log[]>(lk,[])]
  localStorage.setItem(lk,JSON.stringify(logs.value))
}
window.addEventListener('storage',e=>{
  if(e.key===mk) messages.value=readLocal<Message[]>(mk,[])
  if(e.key===lk) logs.value=readLocal<Log[]>(lk,[])
})
