import type { Availability, BookingInput, BookingResult, CampusService, Receipt, Room, Scenario, Segment } from './types'
import { reactive } from 'vue'
import { audit, identity, notify, readLocal } from '../platform'
import { getHomeSchedule, naturalDates, store as academic, timeMinutes } from '../features/academic/academic'
import type { SpaceSlot } from './schedule'
import { mergeRoomInventory, roomBuilding } from './roomInventory'
import { isDate, TODAY, LAST_DAY, NOW, OPEN, CLOSE } from './time'

export const BOOK_KEY = 'cadence.v1.ledger'
export const MODE_KEY = 'cadence.v1.scenario'
export const ROOMS_KEY = 'cadence.rooms'
const loadRooms = () => mergeRoomInventory(readLocal<Room[]>(ROOMS_KEY, []))
export const rooms = reactive<Room[]>(loadRooms())
export function saveRooms() { localStorage.setItem(ROOMS_KEY, JSON.stringify(rooms)) }
window.addEventListener('storage', event => {
  if (event.key === ROOMS_KEY) rooms.splice(0, rooms.length, ...loadRooms())
})
interface Entry { key: string; receipt: Receipt }
interface Rival { roomId: string; date: string; start: number; end: number }
interface Ledger { entries: Entry[]; rivals: Rival[]; classes?:Record<string,SpaceSlot[]>; closures?:SpaceSlot[] }
export function read(): Ledger {
  const raw = localStorage.getItem(BOOK_KEY)
  return raw ? JSON.parse(raw) : { entries: [], rivals: [] }
}
export function save(db:Ledger) { localStorage.setItem(BOOK_KEY,JSON.stringify(db)) }
export function getMode(): Scenario {
  const mode = localStorage.getItem(MODE_KEY)
  return mode === 'timeout' || mode === 'conflict' ? mode : 'normal'
}
function roomById(id: string) {
  const room = rooms.find(r => r.id === id)
  if (!room) throw new Error('找不到这个场地。')
  return room
}
function getBlocks(roomId: string, date: string, db: Ledger, exclude?:string): Segment[] {
  const room = roomById(roomId)
  const blocks: Segment[] = room.enabled===false ? [{start:0,end:1440,kind:'closed'}] : room.id === 'T3-204'
    ? [{ start: 540, end: 640, kind: 'teaching' }, { start: 780, end: 900, kind: 'teaching' }]
    : room.id==='T3-206' ? [{ start: 600, end: 720, kind: 'teaching' }, { start: 780, end: 840, kind: 'reserved' }] : []
  if((room.open??OPEN)>OPEN) blocks.push({start:OPEN,end:room.open!,kind:'closed'})
  if((room.close??CLOSE)<CLOSE) blocks.push({start:room.close!,end:CLOSE,kind:'closed'})
  for(const [id, slots] of Object.entries(db.classes??{})){
    if(id!==exclude) for(const slot of slots) if(slot.roomId===roomId && slot.date===date) blocks.push({...slot,kind:'teaching'})
  }
  const { term, slots: teaching } = academic.value
  for (const slot of teaching) {
    if (slot.roomId !== roomId || slot.id === exclude || db.classes?.[slot.id]) continue
    const period = term.periods[slot.period - 1]
    if (period && naturalDates(term, slot.week, slot.weekday).includes(date)) {
      blocks.push({ start: timeMinutes(period.start), end: timeMinutes(period.end), kind: 'teaching' })
    }
  }
  for(const slot of db.closures??[]) if(slot.roomId===roomId && slot.date===date) blocks.push({...slot,kind:'closed'})
  for (const {receipt: r} of db.entries) {
    if (r.roomId === roomId && r.date === date && ['pending','confirmed','in_use'].includes(r.status)) {
      blocks.push({ start: r.start, end: r.start + r.duration, kind: r.status==='pending'?'pending':'reserved' })
    }
  }
  for (const r of db.rivals) if (r.roomId === roomId && r.date === date) blocks.push({ start: r.start, end: r.end, kind: 'reserved' })
  return blocks
}
function availability(roomId: string, date: string, db: Ledger): Availability {
  const room = roomById(roomId)
  const start = Math.min(OPEN,room.open??OPEN), end = Math.max(CLOSE,room.close??CLOSE)
  const blocks = getBlocks(roomId,date,db)
  const segments: Segment[] = []
  for(let slot=start;slot<end;slot+=5){
    const kind=blocks.find(b=>b.start<=slot&&slot<b.end)?.kind??'free'
    const previous=segments.at(-1)
    if(previous?.kind===kind) previous.end=slot+5
    else segments.push({start:slot,end:slot+5,kind})
  }
  return { room, date, segments }
}
function conflicting(input: Pick<BookingInput, 'roomId' | 'date' | 'start' | 'duration'>, db: Ledger) {
  return availability(input.roomId, input.date, db).segments.find(s => s.kind !== 'free' && s.start < input.start + input.duration && input.start < s.end)
}
type BookingSlot = Omit<BookingInput, 'purpose'>
function availableAlternatives(input: BookingSlot, db: Ledger, limit = 3) {
  const options: Room[] = []
  for (const room of rooms) {
    if (room.id === input.roomId || room.enabled === false || room.capacity < input.people ||
        (input.projector && !room.equipment.includes('投影')) ||
        input.start < (room.open ?? OPEN) || input.start + input.duration > (room.close ?? CLOSE) ||
        conflicting({ ...input, roomId: room.id }, db)) continue
    options.push(room)
    if (options.length === limit) break
  }
  return options
}
function submit(input: BookingInput, key: string): BookingResult {
  const db = read()
  if(identity.value.role!=='student') throw Error('请使用学生身份提交预约。')
  const old = db.entries.find(row => row.key === key && (row.receipt.owner??'student-01')===identity.value.id)
  if (old) {
    const same = (Object.keys(input) as (keyof BookingInput)[]).every(f => old.receipt[f] === input[f])
    if (!same) throw new Error('提交内容已改变，请重新确认。')
    return { kind: 'success', receipt: old.receipt }
  }
  const room = roomById(input.roomId)
  if (room.enabled===false) throw Error('此场地已停用。')
  if (!input.purpose.trim() || input.purpose.length > 100) throw new Error('请填写 1–100 字的预约用途。')
  if (!Number.isInteger(input.people) || input.people < 1 || input.people > room.capacity) throw new Error('请核对人数和场地容量。')
  if (input.projector && !room.equipment.includes('投影')) throw new Error('此场地无法提供投影。')
  if (!isDate(input.date) || input.date < TODAY || input.date > LAST_DAY
    || !Number.isInteger(input.start) || !Number.isInteger(input.duration) || input.start % 5 || input.duration % 5
    || input.duration < 5 || input.start < (room.open??OPEN) || input.start + input.duration > (room.close??CLOSE)
    || (input.date === TODAY && input.start < NOW)) throw new Error('请选择开放范围内的有效日期和时段。')
  const mode = getMode()
  if (mode === 'conflict' && room.id === 'T3-204' && !conflicting(input, db)
    && !db.rivals.some(r => r.roomId === room.id && r.date === input.date)) {
    const start = input.start + Math.min(30, input.duration - 5)
    db.rivals.push({ roomId: room.id, date: input.date, start, end: Math.min(input.start + input.duration, start + 60) })
    localStorage.setItem(BOOK_KEY, JSON.stringify(db))
  }
  const hit = conflicting(input, db)
  if (hit) {
    const alternatives = availableAlternatives(input, db)
    return { kind: 'conflict', start: Math.max(hit.start, input.start), end: Math.min(hit.end, input.start + input.duration), alternatives }
  }
  const id = 'R' + input.date.replaceAll('-', '') + '-' + String(db.entries.length + 1).padStart(4, '0')
  const receipt: Receipt = { ...input, id, owner:identity.value.id, createdAt:NOW, status:room.autoApprove?'confirmed':'pending', history:['学生提交预约'] }
  db.entries.push({ key, receipt })
  localStorage.setItem(BOOK_KEY, JSON.stringify(db))
  const operators = academic.value.accounts.filter(account => account.enabled &&
    account.roles.includes('operator') && account.scope === roomBuilding(room))
  const recipients = operators.length ? operators.map(account => account.id) : ['admin']
  for (const recipient of recipients) notify(recipient, '新的场地预约', room.name + ' · ' + id, '/p/A27?id=' + id)
  audit('提交场地预约',id)
  return mode === 'timeout' ? { kind: 'unknown' } : { kind: 'success', receipt }
}
export const campus: CampusService & {
  getBlocks: typeof getBlocks
  getRoomAvailabilities(ids: string[], date: string): Promise<Availability[]>
  findAlternatives(input: BookingSlot): Room[]
} = {
  getBlocks,
  findAlternatives(input) { return availableAlternatives(input, read()) },
  async getRoomAvailabilities(ids, date) {
    const db = read()
    return ids.map(id => availability(id, date, db))
  },
  async getHome() {
    const {week, events}=getHomeSchedule(TODAY,id=>rooms.find(r=>r.id===id)?.name??(id==='T3-201'?'教三楼 201':id))
    const receipts=read().entries.map(e=>e.receipt).filter(r=>(r.owner??'student-01')===identity.value.id).reverse()
    for(const r of receipts){
      if(r.date===TODAY && ['confirmed','in_use','completed'].includes(r.status)){
        events.push({title:r.purpose,location:rooms.find(x=>x.id===r.roomId)?.name??r.roomId,start:r.start,end:r.start+r.duration,type:'讨论'})
      }
    }
    if(identity.value.id==='student-01')events.push({title:'课设小组例会',start:1110,end:1170,location:'图书馆研讨区',type:'讨论'})
    return {date:TODAY,now:NOW,week,name:identity.value.name,schedule:events.sort((a,b)=>a.start-b.start),receipts}
  },
  async getAvailability(id, date) { return availability(id, date, read()) },
  async submitReservation(input, key) {
    return navigator.locks.request(BOOK_KEY, () => submit(input, key))
  },
}
