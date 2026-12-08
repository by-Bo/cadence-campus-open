export interface Entry { at: string; actor: string; action: string; note: string }
export interface Photo { name: string; url: string }
export interface RecordBase { id: string; owner: string; name: string; history: Entry[] }
export interface Repair extends RecordBase {
  building: string; location: string; description: string; category: string; contact: string;
  photos: Photo[]; proof: Photo[]; worker: string; status: string; assignedAt: number; dueAt: number;
  confirmationAt: number; reminded: boolean; rating?: number;
}
export interface Rule { id: string; building: string; category: string; worker: string; hours: number; automatic: boolean }
export interface Booking { owner: string; name: string; status: string; at: string }
export interface Event extends RecordBase {
  title: string; type: string; building: string; location: string; description: string; cover: Photo[];
  start: string; end: string; deadline: string; capacity: number; condition: string; status: string;
  bookings: Booking[];
}
export interface Claim {
  id: string; owner: string; name: string; clue: string; status: string;
  method: string; confirmed: string[]; history: Entry[];
}
export interface Lost extends RecordBase {
  title: string; type: string; category: string; building: string; date: string; description: string;
  photos: Photo[]; status: string; claims: Claim[]; clue?: string; method?: string;
}
export interface Feedback extends RecordBase {
  category: string; description: string; photos: Photo[]; status: string;
  assignee: string; reply: string; rating?: number;
}
export interface State { repairs: Repair[]; rules: Rule[]; events: Event[]; lost: Lost[]; feedback: Feedback[] }
export const key = 'cadence.operations.v1'
export const buildings = ['第三教学楼', '第一教学楼', '图书馆', '学生公寓']
export const categories = ['水电', '多媒体', '门窗家具', '网络', '其他']
export const workers = [{id:'technician-01',name:'郑远'}]
export const eventTypes = ['讲座', '志愿服务', '文体活动', '其他']
export const itemTypes = ['证件', '电子设备', '衣物', '学习用品', '其他']
export const feedbackTypes = ['教学服务', '后勤服务', '校园设施', '其他']
export const repairStates = ['待受理', '待补充', '待派单', '待接单', '处理中', '待确认', '已完成', '已取消']
export const departments = [{id:'operator',name:'校园运营'}, {id:'logistics',name:'后勤服务'}, {id:'academic',name:'教务管理'}]
export function localDate(delta = 0) {
  const date = new Date(Date.now() + delta)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0,16)
}
export function suggestions(description: string) {
  if (/投影|屏幕|音响|话筒/.test(description)) return '多媒体'
  if (/漏水|电灯|停电|跳闸|插座|水龙头/.test(description)) return '水电'
  if (/网络|wifi|无线|断网/i.test(description)) return '网络'
  if (/门锁|桌|椅|门窗|柜子/.test(description)) return '门窗家具'
  return '其他'
}
export const stamp = () => new Date().toISOString()
export const makeId = (prefix: string) => prefix + '-' + crypto.randomUUID().slice(0,8).toUpperCase()
export const activeBookings = (event: Event) => event.bookings.filter(row => row.status !== '已取消')
export const available = (event: Event) => Math.max(0, event.capacity - activeBookings(event).length)
export const isOverdue = (row: Repair, now = Date.now()) => row.dueAt > 0 && row.dueAt < now && !['已取消','已完成','待确认','待补充'].includes(row.status)
export function formatDate(value: string | number) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '—' : new Intl.DateTimeFormat('zh-CN', {month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hour12:false}).format(date)
}
export const workerName = (id: string) => workers.find(worker => worker.id === id)?.name ?? '未分配'
export function seed(): State {
  const hour = 3600000
  const history = [{at:stamp(),actor:'演示记录',action:'已提交',note:''}]
  const base = {owner:'student-01',name:'林予安',history}
  return {
    repairs:[{...base,id:'BX-2401',building:buildings[0],location:'204 教室讲台',description:'投影机启动后提示无信号。',category:'多媒体',contact:'工作日 14:00–17:00',photos:[],proof:[],worker:'',status:'待受理',assignedAt:0,dueAt:Date.now()+24*hour,confirmationAt:0,reminded:false}],
    rules:[{id:'RULE-01',building:buildings[0],category:'水电',worker:'technician-01',hours:24,automatic:true}],
    events:[
      {id:'HD-2401',owner:'operator-01',name:'顾言',history,title:'从校园出发的城市观察',type:'讲座',building:buildings[0],location:'204 教室',description:'用地图记录熟悉的街道与建筑。请提前 10 分钟到场。',cover:[],start:localDate(48*hour),end:localDate(50*hour),deadline:localDate(24*hour),capacity:1,condition:'全校在校师生',status:'已发布',bookings:[]},
      {id:'HD-2402',owner:'operator-01',name:'顾言',history,title:'图书交换志愿服务',type:'志愿服务',building:'图书馆',location:'一层大厅',description:'负责图书分类和现场引导。',cover:[],start:localDate(72*hour),end:localDate(74*hour),deadline:localDate(48*hour),capacity:16,condition:'全校在校师生',status:'已发布',bookings:[]},
    ],
    lost:[{id:'SW-2401',owner:'demo-finder',name:'志愿服务台',history,title:'深蓝色笔袋',type:'招领',category:'学习用品',building:buildings[0],date:localDate().slice(0,10),description:'在二层公共座椅附近拾到。请提供笔袋内物品的特征。',photos:[],status:'已发布',claims:[]}],
    feedback:[{...base,id:'FK-2401',category:'校园设施',description:'第三教学楼入口附近希望增设楼层指引。',photos:[],status:'待处理',assignee:'',reply:''}],
  }
}
const initial = seed()
export function read(): State {
  const raw = localStorage.getItem(key)
  if (!raw) return structuredClone(initial)
  return JSON.parse(raw) as State
}
