import { request, type PageResult } from '../../services/api'

export type FeedbackStatusCode = 'SUBMITTED' | 'ASSIGNED' | 'PROCESSING' | 'REPLIED' | 'RATED' | 'CLOSED'

export interface FeedbackSummary {
  id: string
  submitterId: string
  submitterName?: string | null
  categoryCode: string
  categoryLabel: string
  description: string
  status: FeedbackStatusCode
  statusLabel: string
  assigneeName?: string | null
  rating?: number | null
  createdAt?: number | null
  updatedAt?: number | null
}

export interface FeedbackTimelineItem {
  actionCode: string
  actionLabel: string
  fromStatus?: string | null
  toStatus: string
  note?: string | null
  actorName: string
  at: number
}

export interface FeedbackView extends FeedbackSummary {
  submitterId: string
  version: number
  assigneeId?: string | null
  departmentRole?: string | null
  ratingComment?: string | null
  ratedAt?: number | null
  closedAt?: number | null
  overdue: boolean
  allowedActions: string[]
  timeline: FeedbackTimelineItem[]
}

export const FEEDBACK_CATEGORIES = [
  { code: 'DORM', label: '宿舍管理', department: '后勤' },
  { code: 'REPAIR', label: '维修报障', department: '后勤' },
  { code: 'CANTEEN', label: '餐饮服务', department: '后勤' },
  { code: 'TEACHING', label: '教学教务', department: '教务' },
  { code: 'SERVICE', label: '校园服务', department: '运营' },
  { code: 'OTHER', label: '其他建议', department: '管理员' },
] as const

export const FEEDBACK_STATUS_LABEL: Record<string, string> = {
  SUBMITTED: '待处理', ASSIGNED: '已分派', PROCESSING: '处理中', REPLIED: '已回复', RATED: '已评价', CLOSED: '已关闭',
}

const key = () => (typeof crypto !== 'undefined' && crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random())

export const feedbackApi = {
  submit(payload: { categoryCode: string; description: string; attachmentIds?: string[] }, idempotencyKey = key()) {
    return request<FeedbackView>('/api/mobile/feedbacks', { method: 'POST', body: payload, idempotencyKey })
  },
  myPage(query: { page?: number; size?: number; status?: string } = {}) {
    return request<PageResult<FeedbackSummary>>('/api/mobile/feedbacks', { query: { ...query } })
  },
  myDetail(id: string) {
    return request<FeedbackView>(`/api/mobile/feedbacks/${encodeURIComponent(id)}`)
  },
  note(id: string, note: string) {
    return request<FeedbackView>(`/api/mobile/feedbacks/${encodeURIComponent(id)}/notes`, { method: 'POST', body: { note } })
  },
  rate(id: string, score: number, comment?: string) {
    return request<FeedbackView>(`/api/mobile/feedbacks/${encodeURIComponent(id)}/rate`, { method: 'POST', body: { score, comment } })
  },
  close(id: string) {
    return request<FeedbackView>(`/api/mobile/feedbacks/${encodeURIComponent(id)}/close`, { method: 'POST', body: {} })
  },
  adminPage(query: { page?: number; size?: number; status?: string; keyword?: string } = {}) {
    return request<PageResult<FeedbackSummary>>('/api/admin/feedbacks', { query: { ...query } })
  },
  adminDetail(id: string) {
    return request<FeedbackView>(`/api/admin/feedbacks/${encodeURIComponent(id)}`)
  },
  assign(id: string, payload: { assigneeId?: string | null; note?: string | null }) {
    return request<FeedbackView>(`/api/admin/feedbacks/${encodeURIComponent(id)}/assign`, { method: 'POST', body: payload })
  },
  reply(id: string, content: string) {
    return request<FeedbackView>(`/api/admin/feedbacks/${encodeURIComponent(id)}/reply`, { method: 'POST', body: { content } })
  },
  adminNote(id: string, note: string) {
    return request<FeedbackView>(`/api/admin/feedbacks/${encodeURIComponent(id)}/notes`, { method: 'POST', body: { note } })
  },
  adminClose(id: string) {
    return request<FeedbackView>(`/api/admin/feedbacks/${encodeURIComponent(id)}/close`, { method: 'POST', body: {} })
  },
}
