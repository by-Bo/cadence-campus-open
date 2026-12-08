import { audit, identity, notify, readLocal } from '../platform'
import { TODAY, NOW, OPEN, CLOSE } from './time'
import {store as academicState} from '../features/academic/academic'
import type { Receipt } from './types'
import { BOOK_KEY, campus, rooms, read, save } from './campus'
export interface SpaceSlot { roomId: string; date: string; start: number; end: number }
const active = ['pending','confirmed','in_use']
export function canManageRoom(id:string) {
  if(identity.value.role==='admin')return true
  if(identity.value.role!=='operator')return false
  return rooms.find(r=>r.id===id)?.location.split(' · ')[0]===identity.value.scope
}
export function overlaps(a: SpaceSlot,b: SpaceSlot) {
  return a.roomId===b.roomId && a.date===b.date && a.start<b.end && b.start<a.end
}
export function previewClassOccupancy(sessionId: string, slots: SpaceSlot[]) {
  const db=read()
  const conflicts=db.entries.filter(({receipt:r})=>active.includes(r.status) && slots.some(s=>overlaps(s,{...r,end:r.start+r.duration}))).map(row=>row.receipt.id)
  const blocked=slots.some((s,i)=>s.start%5!==0 || s.end%5!==0 || s.start<0 || s.start>=s.end || s.end>1440 ||
    slots.slice(0,i).some(x=>overlaps(x,s)) ||
    campus.getBlocks(s.roomId,s.date,db,sessionId).some(b=>b.kind!=='pending' && b.kind!=='reserved' && b.start<s.end && s.start<b.end) ||
    db.rivals.some(x=>overlaps(x,s)) ||
    (s.roomId==='T3-206' && s.start<840 && 780<s.end))
  return {conflicts,blocked}
}
export async function saveClassOccupancy(sessionId:string, slots:SpaceSlot[], options?:{override:boolean;reason:string;expected:string[]}) {
  return navigator.locks.request(BOOK_KEY,()=>{
    const check=previewClassOccupancy(sessionId,slots)
    if(check.blocked) throw Error('与教学或停用时段重叠。')
    const db=read()
    if(check.conflicts.length) {
      if(!options?.override || !options.reason.trim() || !(identity.value.role==='admin' || (identity.value.role==='academic' && academicState.value.roles.academic?.override))) throw Error('存在预约冲突，需要授权确认。')
      if(JSON.stringify([...options.expected].sort())!==JSON.stringify([...check.conflicts].sort())) throw Error('受影响清单已变化，请重新预览。')
      for(const row of db.entries.filter(x=>check.conflicts.includes(x.receipt.id))){
        if(row.receipt.status==='in_use' || row.receipt.date<TODAY || (row.receipt.date===TODAY && row.receipt.start<=NOW)) throw Error('已经开始的预约须人工协调。')
      }
      for(const row of db.entries.filter(x=>check.conflicts.includes(x.receipt.id))){
        row.receipt.status='cancelled'
        row.receipt.reason=options.reason
        row.receipt.history=[...(row.receipt.history??[]),'教务调课退订 · '+options.reason]
      }
    }
    db.classes={...db.classes,[sessionId]:slots}
    save(db)
    for(const id of check.conflicts) notify(db.entries.find(e=>e.receipt.id===id)?.receipt.owner??'student-01','场地预约已退订',options!.reason,'/p/M25?id='+id)
    if(check.conflicts.length) audit('调课退订',check.conflicts.join('、')+' · '+options!.reason)
  })
}
export const bookings = () => read().entries.map(e=>e.receipt).reverse()
export const shortCode = (id:string) => '7294'+id.slice(-4)
export const bookingLabels:Record<Receipt['status'],string> = {pending:'待审核',confirmed:'已确认',in_use:'使用中',completed:'已完成',rejected:'已驳回',cancelled:'已取消',no_show:'已爽约',expired:'审核超时'}
export function settings() {
  return readLocal('cadence.portal.parameters',{checkinGraceMinutes:15,reviewTTLMinutes:120})
}
export function checkinEnd(r: Receipt) {
  return Math.min(r.start + r.duration, r.start + (settings().checkinGraceMinutes ?? 15))
}
export function inCheckinWindow(r: Receipt, minute: number) {
  return r.date === TODAY && Number.isInteger(minute) && minute >= r.start && minute < checkinEnd(r)
}
export async function bookingAction(id:string, action:'approve'|'reject'|'cancel'|'checkin'|'manual', reason='', minute=NOW) {
  return navigator.locks.request(BOOK_KEY,()=>{
    const db=read(), r=db.entries.find(e=>e.receipt.id===id)?.receipt
    if(!r) throw Error('预约不存在。')
    const staff=canManageRoom(r.roomId)
    if(action!=='cancel' && !staff) throw Error('当前身份无权办理此操作。')
    if(action==='cancel' && !staff && (r.owner??'student-01')!==identity.value.id) throw Error('只能取消本人预约。')
    if(!Number.isInteger(minute)||minute<0||minute>=1440)throw Error('请检查当前演示时刻。')
    if(['reject','cancel','manual'].includes(action) && !reason.trim())throw Error('请填写办理原因。')
    if(action==='approve' || action==='reject') {
      if(r.status!=='pending') throw Error('该预约已完成审核。')
      if(r.date<TODAY || (r.date===TODAY && minute>=Math.min(r.start,(r.createdAt??NOW)+(settings().reviewTTLMinutes??120))))throw Error('预约审核期限已过。')
      r.status=action==='approve'?'confirmed':'rejected'
    } else if(action==='cancel'){
      if(!['pending','confirmed'].includes(r.status)) throw Error('当前状态无法取消。')
      if(r.date<TODAY || (r.date===TODAY && r.start<=minute)) throw Error('场次已开始。')
      r.status='cancelled'
    } else {
      if(r.checkedAt!==undefined) return r
      if(r.status!=='confirmed' && !(action==='manual' && r.status==='no_show')) throw Error('此预约未确认或凭证已失效。')
      if(action==='checkin' && !inCheckinWindow(r, minute)) throw Error('当前时间不在核销时窗。')
      r.checkedAt=minute
      r.status=minute>=r.start+r.duration?'completed':'in_use'
    }
    r.reason=reason || undefined
    r.history=[...(r.history??[]),bookingLabels[r.status]+(reason?' · '+reason:'')]
    save(db)
    notify(r.owner??'student','预约'+bookingLabels[r.status],r.id+(reason?' · '+reason:''),'/p/M25?id='+r.id)
    audit('预约'+bookingLabels[r.status],r.id)
    return r
  })
}
export async function simulateClock(minute:number) {
  return navigator.locks.request(BOOK_KEY,()=>{
    const db=read()
    for(const {receipt:r} of db.entries){
      if(r.date!==TODAY) continue
      let next=r.status
      if(r.status==='pending' && minute>=Math.min(r.start,(r.createdAt??NOW)+(settings().reviewTTLMinutes??120))) next='expired'
      if(r.status==='confirmed' && minute >= checkinEnd(r)) next='no_show'
      if(r.status==='in_use' && minute>=r.start+r.duration) next='completed'
      if(next!==r.status){
        r.status=next
        r.history=[...(r.history??[]),bookingLabels[next]+' · 系统']
        notify(r.owner??'student','预约'+bookingLabels[next],r.id,'/p/M25?id='+r.id)
      }
    }
    save(db)
  })
}
export function getResourceMetrics(date:string) {
  const rows=bookings().filter(r=>r.date===date)
  const db=read()
  let openMinutes=0, elapsedOpenMinutes=0
  for (const room of rooms.filter(r=>r.enabled!==false)){
    const blocked=campus.getBlocks(room.id,date,db).filter(s=>s.kind==='teaching'||s.kind==='closed')
    for(let minute=room.open??OPEN;minute<(room.close??CLOSE);minute+=5){
      if(blocked.some(s=>s.start<=minute && minute<s.end))continue
      openMinutes+=5
      if(date<TODAY || (date===TODAY && minute<NOW)) elapsedOpenMinutes+=5
    }
  }
  return {openMinutes,elapsedOpenMinutes,holdMinutes:rows.filter(r=>active.includes(r.status)).reduce((n,r)=>n+r.duration,0),usedMinutes:rows.filter(r=>r.status==='completed'&&r.checkedAt!==undefined).reduce((n,r)=>n+r.duration,0),rows}
}
