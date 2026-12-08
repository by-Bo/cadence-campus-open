import { request, type PageResult } from '../../services/api'

export interface StayView {
  id: string
  studentId: string
  studentName?: string | null
  bedId: string
  bedCode: string
  roomCode: string
  roomName: string
  buildingCode?: string | null
  floorNo?: number | null
  startsAt: number
  endsAt?: number | null
  active: boolean
  stayType?: string | null
  changeReason?: string | null
}

export interface DormMyView {
  studentId: string
  studentName?: string | null
  inDorm: boolean
  current?: StayView | null
  history: StayView[]
}

export interface BedView {
  bedId: string
  bedCode: string
  enabled: boolean
  occupied: boolean
  studentId?: string | null
  studentName?: string | null
  occupiedSince?: number | null
}

export interface DormRoomView {
  spaceId: string
  roomCode: string
  roomName: string
  buildingCode?: string | null
  floorNo?: number | null
  capacity?: number | null
  bedCount: number
  occupiedCount: number
  enabled: boolean
  beds: BedView[]
}

export const dormApi = {
  my() {
    return request<DormMyView>('/api/mobile/dorm/my')
  },
  rooms(query: { building?: string; page?: number; size?: number } = {}) {
    return request<PageResult<DormRoomView>>('/api/admin/dorm/rooms', { query: { ...query } })
  },
  room(spaceId: string) {
    return request<DormRoomView>(`/api/admin/dorm/rooms/${encodeURIComponent(spaceId)}`)
  },
  stays(query: { page?: number; size?: number; active?: boolean; studentId?: string; building?: string } = {}) {
    return request<PageResult<StayView>>('/api/admin/dorm/stays', { query: { ...query } })
  },
  stay(id: string) {
    return request<StayView>(`/api/admin/dorm/stays/${encodeURIComponent(id)}`)
  },
  checkIn(payload: { bedId: string; studentId: string; startsAt?: number | null; reason?: string | null }) {
    return request<StayView>('/api/admin/dorm/stays', { method: 'POST', body: payload })
  },
  transfer(stayId: string, payload: { newBedId: string; reason?: string | null; effectiveAt?: number | null }) {
    return request<StayView>(`/api/admin/dorm/stays/${encodeURIComponent(stayId)}/transfer`, { method: 'POST', body: payload })
  },
  checkout(stayId: string, reason?: string | null) {
    return request<StayView>(`/api/admin/dorm/stays/${encodeURIComponent(stayId)}/checkout`, { method: 'POST', body: { reason } })
  },
}

export const STAY_TYPE_LABEL: Record<string, string> = { CHECK_IN: '入住', TRANSFER: '调宿' }
