export type Scenario = 'normal' | 'conflict' | 'timeout'
export interface Room { id: string; number: string; name: string; location: string; capacity: number; equipment: string[]; enabled?: boolean; autoApprove?: boolean; open?: number; close?: number; description?:string }
export interface Segment { start: number; end: number; kind: 'free' | 'teaching' | 'reserved' | 'pending' | 'closed' }
export interface Availability { room: Room; date: string; segments: Segment[] }
export interface BookingInput { roomId: string; date: string; start: number; duration: number; people: number; projector: boolean; purpose: string }
export interface Receipt extends BookingInput { id: string; status: 'pending'|'confirmed'|'in_use'|'completed'|'rejected'|'cancelled'|'no_show'|'expired'; owner?: string; createdAt?:number; checkedAt?:number; reason?:string; history?:string[] }
export interface Conflict { kind: 'conflict'; start: number; end: number; alternatives: Room[] }
export type BookingResult = { kind: 'success'; receipt: Receipt } | Conflict | { kind: 'unknown' }
export interface EventItem { id?: string; title: string; location: string; start: number; end: number; type: '课程' | '讨论' }
export interface HomeData { date: string; now: number; week: number; name: string; schedule: EventItem[]; receipts: Receipt[] }
export interface CampusService {
  getHome(): Promise<HomeData>
  getAvailability(roomId: string, date: string): Promise<Availability>
  submitReservation(input: BookingInput, key: string): Promise<BookingResult>
}
