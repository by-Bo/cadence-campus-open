import { request, type PageResult } from '../../services/api'

export type LeaveStatusCode =
  | 'PENDING' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN' | 'CLOSE_PENDING' | 'CLOSED' | 'EXPIRED'

export interface LeaveSummary {
  id: string
  studentId: string
  studentName?: string | null
  className?: string | null
  startsAt: number
  endsAt: number
  reason: string
  status: LeaveStatusCode
  statusLabel: string
  overdue: boolean
  attachmentCount: number
}

export interface LeaveTimelineItem {
  actionCode: string
  actionLabel: string
  fromStatus?: string | null
  toStatus: string
  reason?: string | null
  actorName: string
  at: number
}

export interface LeaveAttachment {
  id: string
  name: string
  mimeType?: string | null
  sizeBytes?: number | null
  status?: string | null
}

export interface LeaveView extends LeaveSummary {
  approverId?: string | null
  approverName?: string | null
  version: number
  createdAt?: number | null
  updatedAt?: number | null
  canWithdraw: boolean
  canClose: boolean
  canApprove: boolean
  canReject: boolean
  canConfirmClose: boolean
  attachments: LeaveAttachment[]
  timeline: LeaveTimelineItem[]
}

export interface LeaveCreatePayload {
  startsAt: number
  endsAt: number
  reason: string
  contactPhone?: string | null
  attachmentIds?: string[]
}

export interface LeavePageQuery {
  page?: number
  size?: number
  status?: string
  studentId?: string
  from?: number
  through?: number
  keyword?: string
}

const key = () => (typeof crypto !== 'undefined' && crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random())

export const leaveApi = {
  myPage(query: LeavePageQuery = {}) {
    return request<PageResult<LeaveSummary>>('/api/mobile/leaves', { query: { ...query } })
  },
  myDetail(id: string) {
    return request<LeaveView>(`/api/mobile/leaves/${encodeURIComponent(id)}`)
  },
  create(payload: LeaveCreatePayload, idempotencyKey = key()) {
    return request<LeaveView>('/api/mobile/leaves', { method: 'POST', body: payload, idempotencyKey })
  },
  withdraw(id: string, reason?: string, idempotencyKey = key()) {
    return request<LeaveView>(`/api/mobile/leaves/${encodeURIComponent(id)}/withdraw`, {
      method: 'POST', body: { reason }, idempotencyKey,
    })
  },
  requestClose(id: string, reason?: string, idempotencyKey = key()) {
    return request<LeaveView>(`/api/mobile/leaves/${encodeURIComponent(id)}/close`, {
      method: 'POST', body: { reason }, idempotencyKey,
    })
  },
  adminPage(query: LeavePageQuery = {}) {
    return request<PageResult<LeaveSummary>>('/api/admin/leaves', { query: { ...query } })
  },
  adminDetail(id: string) {
    return request<LeaveView>(`/api/admin/leaves/${encodeURIComponent(id)}`)
  },
  approve(id: string, reason?: string, idempotencyKey = key()) {
    return request<LeaveView>(`/api/admin/leaves/${encodeURIComponent(id)}/approve`, {
      method: 'POST', body: { reason }, idempotencyKey,
    })
  },
  reject(id: string, reason?: string, idempotencyKey = key()) {
    return request<LeaveView>(`/api/admin/leaves/${encodeURIComponent(id)}/reject`, {
      method: 'POST', body: { reason }, idempotencyKey,
    })
  },
  confirmClose(id: string, reason?: string, idempotencyKey = key()) {
    return request<LeaveView>(`/api/admin/leaves/${encodeURIComponent(id)}/confirm-close`, {
      method: 'POST', body: { reason }, idempotencyKey,
    })
  },
}

export const LEAVE_STATUS_LABEL: Record<string, string> = {
  PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回', WITHDRAWN: '已撤回',
  CLOSE_PENDING: '待销假确认', CLOSED: '已销假', EXPIRED: '已过期',
}
