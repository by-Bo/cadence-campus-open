import { ApiError, clearAccessToken, hasAccessToken, request, setAccessToken, type PageQuery, type PageResult, type RequestOptions } from './api'
import type { Availability, BookingInput, BookingResult, Conflict, HomeData, Receipt } from './types'
import type { Role } from '../platform'

export const API = {
  auth: '/api/auth',
  files: '/api/files',
  mobile: '/api/mobile',
  admin: '/api/admin',
} as const

export interface LoginInput { accountNo: string; password: string; role?: Role }
export interface RegistrationInput { accountNo: string; displayName: string; password: string }
export interface SessionResponse {
  accessToken: string; expiresAt: number; accountId: string; displayName: string
  activeRole: Role; roles: Role[]; mustChangePassword: boolean; permissions: string[]
}

export const authApi = {
  register(input: RegistrationInput) {
    return request<void>(API.auth + '/register', { method: 'POST', body: input, anonymous: true })
  },
  async login(input: LoginInput) {
    const session = await request<SessionResponse>(API.auth + '/login', {
      method: 'POST', body: input, anonymous: true,
    })
    setAccessToken(session.accessToken)
    return session
  },
  me() { return request<Omit<SessionResponse, 'accessToken'>>(API.auth + '/me') },
  async switchRole(role: Role) {
    const session = await request<SessionResponse>(API.auth + '/switch-role', { method: 'POST', body: { role } })
    setAccessToken(session.accessToken)
    return session
  },
  changePassword: (currentPassword: string, newPassword: string) =>
    request<unknown>(API.auth + '/change-password', { method: 'POST', body: { currentPassword, newPassword } }),
  async logout() {
    try { await request<unknown>(API.auth + '/logout', { method: 'POST' }) }
    finally { clearAccessToken() }
  },
}

export const baselineApi = {
  health: () => request<{ status: string }>('/api/health', { anonymous: true }),
}

export interface RoomSearch {
  date: string; start?: number; duration: number; people: number; projector: boolean; building?: string
}
export interface RoomSearchResult { rooms: Availability[]; queriedAt: number }
export interface ReservationDecision { action: 'APPROVE' | 'REJECT' | 'CANCEL'; reason?: string }

function isConflict(value: unknown): value is Conflict {
  return typeof value === 'object' && value !== null && 'kind' in value && value.kind === 'conflict' &&
    'start' in value && typeof value.start === 'number' &&
    'end' in value && typeof value.end === 'number' &&
    'alternatives' in value && Array.isArray(value.alternatives)
}

export const campusApi = {
  getHome: () => request<HomeData>(API.mobile + '/me/home'),
  getAvailability: (roomId: string, date: string) =>
    request<Availability>(API.mobile + '/rooms/' + encodeURIComponent(roomId) + '/availability', { query: { date } }),
  searchRooms: (input: RoomSearch) =>
    request<RoomSearchResult>(API.mobile + '/rooms/availability', { query: { ...input } }),
  async submitReservation(input: BookingInput, key: string): Promise<BookingResult> {
    if (!key) throw new Error('预约必须携带幂等键')
    try {
      return await request<BookingResult>(API.mobile + '/reservations', {
        method: 'POST', body: input, idempotencyKey: key,
      })
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.status === 409 && isConflict(error.data)) return error.data
        // The server may have committed before the connection failed. The caller must query the original key.
        if (['CLIENT_TIMEOUT', 'CLIENT_NETWORK_ERROR'].includes(error.code)) return { kind: 'unknown' }
      }
      throw error
    }
  },
  reconcile: (key: string) =>
    request<{ state: 'FOUND' | 'NOT_FOUND' | 'PROCESSING'; receipt?: Receipt }>(
      API.mobile + '/reservations/by-idempotency/' + encodeURIComponent(key)),
  myReservations: (page: PageQuery) =>
    request<PageResult<Receipt>>(API.mobile + '/reservations', { query: { ...page } }),
  reservation: (id: string) => request<Receipt>(API.mobile + '/reservations/' + encodeURIComponent(id)),
  cancel: (id: string, reason: string, key: string) =>
    request<Receipt>(API.mobile + '/reservations/' + encodeURIComponent(id) + '/cancel',
      { method: 'POST', body: { reason }, idempotencyKey: key }),
  adminReservations: (page: PageQuery, filter: { date?: string; spaceId?: string; status?: string } = {}) =>
    request<PageResult<Receipt>>(API.admin + '/reservations', { query: { ...page, ...filter } }),
  adminReservation: (id: string) => request<Receipt>(API.admin + '/reservations/' + encodeURIComponent(id)),
  checkIn: (input: CheckInInput, key: string) =>
    request<{ receipt: Receipt; checkedAt: number }>(API.admin + '/reservations/check-in',
      { method: 'POST', body: input, idempotencyKey: key }),
  decision: (id: string, input: ReservationDecision, key: string) =>
    request<Receipt>(API.admin + '/reservations/' + encodeURIComponent(id) + '/decision',
      { method: 'POST', body: input, idempotencyKey: key }),
}

export interface AttendancePublishSession {
  classSessionId: string; teachingClassId: string; classCode: string; courseName: string
  sessionDate: string; startMinute: number; endMinute: number
}
export interface TeachingAttendanceTask {
  id: string; classSessionId: string; courseName: string; classCode: string; sessionDate: string; opensAt: string; closesAt: string; status: string
}
const attendanceTasks = API.admin + '/attendance/tasks'
export const attendanceApi = {
  publishableSessions: (from: string) =>
    request<AttendancePublishSession[]>(attendanceTasks + '/publishable-sessions', { query: { from } }),
  recentTasks: () =>
    request<PageResult<TeachingAttendanceTask>>(attendanceTasks, { query: { page: 1, size: 20 } }),
  publish: (input: { classSessionId: string; teachingClassId: string; opensAt: string; closesAt: string }) =>
    request<{ task: TeachingAttendanceTask }>(attendanceTasks, { method: 'POST', body: input }),
}

/** Stable base routes for domain-specific clients. Each owner adds typed methods. */
export const domainRoutes = {
  identity: { mobile: '/me/profile', admin: '/accounts' },
  space: { mobile: '/spaces/tree', admin: '/spaces' },
  portal: { mobile: '/guides', admin: '/notices' },
  academic: { mobile: '/timetable', admin: '/class-sessions' },
  attendance: { mobile: '/attendance/tasks', admin: '/attendance/records' },
  leave: { mobile: '/leaves', admin: '/leaves' },
  dorm: { mobile: '/dorm/my', admin: '/dorm/stays' },
  repair: { mobile: '/repairs', admin: '/repairs' },
  reservation: { mobile: '/reservations', admin: '/reservations' },
  activity: { mobile: '/activities', admin: '/activities' },
  lostfound: { mobile: '/lost-found', admin: '/lost-found/reviews' },
  feedback: { mobile: '/feedbacks', admin: '/feedbacks' },
  notify: { mobile: '/messages', admin: '/messages/deliveries' },
  ai: { mobile: '/assistant/query', admin: '/ai/knowledge' },
  analytics: { admin: '/analytics/overview' },
  system: { mobile: '/dicts', admin: '/params' },
} as const

export type CheckInInput =
  | { code: string; mode: 'SCAN' | 'MANUAL_CODE' }
  | { reservationId: string; mode: 'BACKFILL'; reason: string; actualTime: number }

export interface ClassSessionInput {
  teachingClassId: string; roomId: string; date: string; start: number; end: number
}
export interface OccupancyPreview { previewToken: string; conflicts: unknown[]; affectedReservations: string[] }
export const academicApi = {
  preview: (input: ClassSessionInput) =>
    request<OccupancyPreview>(API.admin + '/class-sessions/occupancy-preview', { method: 'POST', body: input }),
  override: (input: ClassSessionInput & { previewToken: string; reason: string }, key: string) =>
    request<{ cancelledIds: string[]; auditId: string }>(API.admin + '/class-sessions/override',
      { method: 'POST', body: input, idempotencyKey: key }),
}
// Guard the owned module clients even if a session changes between UI render and click.
function requestWithSession<T>(path: string, options?: RequestOptions): Promise<T> {
  if (!hasAccessToken()) return Promise.reject(new ApiError(401, 'CLIENT_AUTH_REQUIRED', '当前没有真实访问凭证'))
  return request<T>(path, options)
}
export interface AssistantQuery {
  sessionId: string; question: string; overrides?: Partial<RoomSearch>
}
export interface AssistantOptionItem { value: string; label: string }
export interface AssistantFieldSpec {
  name: string; label: string; inputType: 'text' | 'textarea' | 'date' | 'time' | 'number' | 'checkbox' | 'select' | 'datetime'
  required: boolean; options?: AssistantOptionItem[]
}
export interface AssistantActionCard {
  ticket: string; actionType: 'ROOM_BOOKING' | 'REPAIR_CREATE' | 'LEAVE_CREATE' | 'ACTIVITY_SIGNUP' | string
  title: string; summary: string; expiresAt: number; editable: boolean
  fields: Record<string, unknown>; fieldSpecs: AssistantFieldSpec[]; submitLabel: string
}
export interface AssistantUiDirective {
  type: 'OPEN_FILE_PICKER' | string; title: string; hint: string
  endpoint: string; templateUrl?: string | null; meta?: Record<string, unknown>; options?: AssistantOptionItem[]
}
export interface AssistantTimetableCard {
  id: string; bizDate: string; week: number; weekday: number; periodNo: number | null; periodName: string | null
  startTime: string; endTime: string; courseName: string; classCode: string; teacherName: string | null; roomName: string | null
}
export interface AssistantActivityCard {
  index: number; activityId: string; title: string; date: string; timeRange: string
  location: string; quota: number; remainQuota: number; status: string; signedUp: boolean
}
export interface AssistantProgressCard {
  category: string; categoryLabel: string; bizId: string; title: string
  status: string; statusLabel: string; detail: string; time: string; route: string
}
export interface AssistantActionResult {
  actionType: string; status: string; statusLabel: string; bizId: string | null
  title: string; message: string; route: string; detail?: unknown
  conflictAlternatives?: { id: string; number: string; name: string; location: string; capacity: number; equipment: string[] }[]
}
export interface AssistantResponse {
  mode: 'NORMAL' | 'DEGRADED'; extractedSlots: Partial<RoomSearch>; followUpQuestion?: string
  policyCitations: { guideId: string; versionId: string; title: string; anchor: string; text: string }[]
  availableRooms: Availability[]; queriedAt?: number | null; draftPayload?: BookingInput | null
  answer?: string | null; qaId?: string | null; warnings?: string[] | null
  intent?: string | null; actionCard?: AssistantActionCard | null; uiDirective?: AssistantUiDirective | null
  timetable?: AssistantTimetableCard[]; activities?: AssistantActivityCard[]; progressItems?: AssistantProgressCard[]
}
export interface ScheduleImportScopeItem {
  teachingClassId: string; classCode: string; courseName: string; teacherName: string | null
  rowCount: number; sessionCount: number; ownClass: boolean
}
export interface ScheduleImportConflictItem {
  row: number; dimension: 'TEACHER' | 'ROOM' | 'CLASS' | string; message: string; rawValue: string
}
export interface ScheduleImportIssue {
  row: number; field: string; message: string; code: string; rawValue: string
}
export interface ScheduleImportPreview {
  batchId: string; fileName: string; semesterId: string | null; semesterName: string | null
  totalRows: number; validRows: number; invalidRows: number; totalSessions: number; canConfirm: boolean
  approvalMode: 'DIRECT' | 'REVIEW_REQUIRED'; approvalReason: string
  scope: ScheduleImportScopeItem[]; conflicts: ScheduleImportConflictItem[]
  issues: ScheduleImportIssue[]; warnings: ScheduleImportIssue[]
}
export interface ScheduleImportConfirmOutcome {
  mode: 'DIRECT' | 'REVIEW_REQUIRED'; status: string; batchId: string; requestId: string | null
  importedRows: number; importedSessions: number; message: string
}
export interface ScheduleChangeRequest {
  id: string; batchId: string; semesterId: string; semesterName: string | null
  applicantId: string; applicantName: string | null; status: string; statusLabel: string
  reason: string | null; summary: string | null; reviewerId: string | null; reviewComment: string | null
  reviewedAt: string | null; createdAt: string | null
}
export interface AiKnowledge { id: string; versionId: string; title: string; anchor: string; content: string; enabled: boolean; effectiveFrom: string | null; effectiveTo: string | null; status: string }
export interface AiFeedback { id: string; qaId: string; rating: 'HELPFUL' | 'UNHELPFUL'; comment: string | null; createdAt: string }
export interface AiEvalResult { id: string; caseId: string; runId: string; passed: boolean; resultJson: string; modelVersion: string | null; createdAt: string }
export const assistantApi = {
  feedback: (qaId: string, rating: 'HELPFUL' | 'UNHELPFUL', comment?: string) =>
    requestWithSession<unknown>(API.mobile + '/assistant/feedback', { method: 'POST', body: { qaId, rating, comment } }),
  knowledge: (page: PageQuery) =>
    requestWithSession<PageResult<AiKnowledge>>(API.admin + '/ai/knowledge', { query: { ...page } }),
  feedbacks: (page: PageQuery) =>
    requestWithSession<PageResult<AiFeedback>>(API.admin + '/ai/feedbacks', { query: { ...page } }),
  evalRuns: (page: PageQuery) =>
    requestWithSession<PageResult<AiEvalResult>>(API.admin + '/ai/eval-runs', { query: { ...page } }),
  query: (input: AssistantQuery) =>
    requestWithSession<AssistantResponse>(API.mobile + '/assistant/query', { method: 'POST', body: input, timeoutMs: 40000 }),
  prepareAction: (input: { sessionId: string; actionType: string; targetId: string; params?: Record<string, unknown> }) =>
    requestWithSession<AssistantActionCard>(API.mobile + '/assistant/actions/prepare', { method: 'POST', body: input }),
  confirmAction: (ticket: string, overrides: Record<string, unknown>, idempotencyKey: string) =>
    requestWithSession<AssistantActionResult>(API.mobile + '/assistant/actions/' + encodeURIComponent(ticket) + '/confirm', {
      method: 'POST', body: { overrides }, idempotencyKey,
    }),
  cancelAction: (ticket: string) =>
    requestWithSession<null>(API.mobile + '/assistant/actions/' + encodeURIComponent(ticket) + '/cancel', { method: 'POST' }),
}
export const scheduleImportApi = {
  preview: (file: File, semesterId?: string) => {
    const body = new FormData()
    body.set('file', file)
    return requestWithSession<ScheduleImportPreview>(API.mobile + '/schedules/import/preview', {
      method: 'POST', body, query: semesterId ? { semesterId } : undefined, timeoutMs: 30000,
    })
  },
  confirm: (batchId: string, reason?: string) =>
    requestWithSession<ScheduleImportConfirmOutcome>(API.mobile + '/schedules/import/' + encodeURIComponent(batchId) + '/confirm', {
      method: 'POST', body: reason ? { reason } : {},
    }),
  template: (semesterId?: string) =>
    requestWithSession<Blob>(API.mobile + '/schedules/import/template', {
      query: semesterId ? { semesterId } : undefined, responseType: 'blob',
    }),
  myRequests: (page: PageQuery) =>
    requestWithSession<PageResult<ScheduleChangeRequest>>(API.mobile + '/schedules/import/requests', { query: { ...page } }),
  adminRequests: (page: PageQuery, status?: string) =>
    requestWithSession<PageResult<ScheduleChangeRequest>>(API.admin + '/schedules/import-requests', { query: { ...page, status } }),
  approve: (id: string, comment?: string) =>
    requestWithSession<ScheduleChangeRequest>(API.admin + '/schedules/import-requests/' + encodeURIComponent(id) + '/approve', {
      method: 'POST', body: { comment },
    }),
  reject: (id: string, comment?: string) =>
    requestWithSession<ScheduleChangeRequest>(API.admin + '/schedules/import-requests/' + encodeURIComponent(id) + '/reject', {
      method: 'POST', body: { comment },
    }),
}

// Portal endpoints use server-issued identifiers and audience/scope data.
// Local demo publications intentionally have different types and are not adapted.
export interface PortalAudience {
  visibleRoles: (Role | '*')[]; scopeType: string; scopeId: string
}
export interface PortalNotice {
  id: string; title: string; body: string; visibleRoles: string; scopeType: string;
  scopeId: string; status: string; publishedAt: string | null; read: boolean | null
}
export interface PortalGuide {
  id: string; versionId: string; guideCode: string; title: string; versionNo: number;
  content: string; visibleRoles: string; scopeType: string; scopeId: string; status: string;
  effectiveFrom: string | null; effectiveTo: string | null
}
export interface NoticeInput { title: string; body: string; audience: PortalAudience }
export interface GuideInput {
  guideCode: string; title: string; content: string; audience: PortalAudience;
  effectiveFrom?: string | null; effectiveTo?: string | null
}
export interface PortalServiceEntry { code: string; title: string; path: string }
export interface PortalWorkbench {
  role: Role; home: PortalHome | null; sections: Record<string, unknown>; unavailable: string[]
}
export interface PortalEvent {
  id: string; title: string; location: string; start: number; end: number; type: string; teachingClassId?: string
}
export interface PortalHome {
  date: string; now: number; week: number; name: string; semesterId?: string | null; schedule: PortalEvent[]; receipts: Receipt[]
}

const endpointId = (id: string) => encodeURIComponent(id)
export const portalApi = {
  home: (date?: string) => requestWithSession<PortalHome>(API.mobile + '/me/home', { query: { date } }),
  services: () => requestWithSession<PortalServiceEntry[]>(API.mobile + '/services'),
  workbench: () => requestWithSession<PortalWorkbench>(API.admin + '/workbench'),
  notices: (page: PageQuery, q?: string, admin = false) =>
    requestWithSession<PageResult<PortalNotice>>((admin ? API.admin : API.mobile) + '/notices', { query: { ...page, q } }),
  notice: (id: string, admin = false) =>
    requestWithSession<PortalNotice>((admin ? API.admin : API.mobile) + '/notices/' + endpointId(id)),
  markRead: (id: string) =>
    requestWithSession<null>(API.mobile + '/notices/' + endpointId(id) + '/read', { method: 'POST' }),
  createNotice: (input: NoticeInput) =>
    requestWithSession<PortalNotice>(API.admin + '/notices', { method: 'POST', body: input }),
  editNotice: (id: string, input: NoticeInput) =>
    requestWithSession<PortalNotice>(API.admin + '/notices/' + endpointId(id), { method: 'PUT', body: input }),
  setNoticeStatus: (id: string, action: 'publish' | 'withdraw') =>
    requestWithSession<PortalNotice>(API.admin + '/notices/' + endpointId(id) + '/' + action, { method: 'POST' }),
  guides: (page: PageQuery, q?: string, admin = false) =>
    requestWithSession<PageResult<PortalGuide>>((admin ? API.admin : API.mobile) + '/guides', { query: { ...page, q } }),
  guide: (id: string, admin = false) =>
    requestWithSession<PortalGuide>((admin ? API.admin : API.mobile) + '/guides/' + endpointId(id)),
  createGuide: (input: GuideInput) =>
    requestWithSession<PortalGuide>(API.admin + '/guides', { method: 'POST', body: input }),
  newGuideVersion: (id: string, input: GuideInput) =>
    requestWithSession<PortalGuide>(API.admin + '/guides/' + endpointId(id) + '/versions', { method: 'POST', body: input }),
  setGuideStatus: (versionId: string, action: 'publish' | 'withdraw') =>
    requestWithSession<PortalGuide>(API.admin + '/guides/versions/' + endpointId(versionId) + '/' + action, { method: 'POST' }),
}

export interface FileAttachment { fileId: string; originalName: string; mimeType: string; size: number }

export const fileApi = {
  list: (bizType: string, bizId: string) =>
    request<FileAttachment[]>(API.files + '/list', { query: { bizType, bizId } }),
  upload: (bizType: string, bizId: string, file: File) => {
    const body = new FormData()
    body.set('bizType', bizType)
    body.set('bizId', bizId)
    body.set('file', file)
    return request<FileAttachment>(API.files + '/upload', { method: 'POST', body })
  },
  download: (fileId: string) =>
    request<Blob>(API.files + '/' + encodeURIComponent(fileId), { responseType: 'blob' }),
}

/** Typed clients for owner 1: identity / space / system. Pages remain in demo mode until leader integration. */
export interface IdentityScope { type: string; id: string }
export interface IdentityAccount {
  id: string; accountNo: string; displayName: string; enabled: boolean
  mustChangePassword: boolean; createdAt: number; roles: string[]; scopes: IdentityScope[]
}
export interface IdentityProfile {
  accountId: string; accountNo: string; displayName: string; phone?: string
  email?: string; avatar?: string; roles: string[]; scopes: IdentityScope[]
}
export interface IdentityRole {
  roleCode: string; roleName: string; enabled: boolean; grantCount: number
  pages: string[]; overrideBooking: boolean
}
export interface IdentityOrg {
  id: string; orgCode: string; orgName: string; nodeType: string; parentId?: string
  enabled: boolean; memberCount: number; counselor?: string
}
export interface IdentityMember { accountId: string; accountNo: string; displayName: string; memberRole: string }
export interface ResetApply { requestNo: string; expiresAt: number; status: string }
export interface ResetProgress { requestNo: string; status: string; expiresAt: number; attemptsLeft: number; codeIssued: boolean }
export interface ResetRequestView {
  requestNo: string; accountNo: string; displayName: string; status: string
  createdAt: number; expiresAt: number; attempts: number
}
export const identityApi = {
  profile: () => request<IdentityProfile>(API.mobile + '/me/profile'),
  saveProfile: (input: { phone?: string; email?: string; avatar?: string }) =>
    request<IdentityProfile>(API.mobile + '/me/profile', { method: 'PUT', body: input }),
  myRoles: () => request<IdentityScope[]>(API.mobile + '/me/roles'),
  bootstrap: (secret: string, password: string) =>
    request<null>(API.auth + '/bootstrap', { method: 'POST', body: { secret, password }, anonymous: true }),
  accounts: (page: PageQuery, filter: { accountNo?: string; displayName?: string; enabled?: boolean; role?: string } = {}) =>
    request<PageResult<IdentityAccount>>(API.admin + '/accounts', { query: { ...page, ...filter } }),
  createAccount: (input: { accountNo: string; displayName: string; initialPassword: string; roles: string[]; scopeType?: string; scopeId?: string }) =>
    request<IdentityAccount>(API.admin + '/accounts', { method: 'POST', body: input }),
  updateAccount: (id: string, input: { displayName?: string; enabled?: boolean; roles?: string[]; scopeType?: string; scopeId?: string }) =>
    request<IdentityAccount>(API.admin + '/accounts/' + encodeURIComponent(id), { method: 'PUT', body: input }),
  roles: () => request<IdentityRole[]>(API.admin + '/roles'),
  updateRole: (code: string, input: { pages?: string[]; enabled?: boolean }) =>
    request<IdentityRole>(API.admin + '/roles/' + encodeURIComponent(code), { method: 'PUT', body: input }),
  orgs: (page: PageQuery, filter: { parentId?: string; nodeType?: string } = {}) =>
    request<PageResult<IdentityOrg>>(API.admin + '/orgs', { query: { ...page, ...filter } }),
  createOrg: (input: { orgCode: string; orgName: string; nodeType: string; parentId?: string }) =>
    request<IdentityOrg>(API.admin + '/orgs', { method: 'POST', body: input }),
  updateOrg: (id: string, input: { orgName?: string; enabled?: boolean }) =>
    request<IdentityOrg>(API.admin + '/orgs/' + encodeURIComponent(id), { method: 'PUT', body: input }),
  members: (orgId: string) => request<IdentityMember[]>(API.admin + '/orgs/' + encodeURIComponent(orgId) + '/members'),
  addMember: (orgId: string, accountId: string, memberRole: string) =>
    request<IdentityMember>(API.admin + '/orgs/' + encodeURIComponent(orgId) + '/members',
      { method: 'POST', body: { accountId, memberRole } }),
  removeMember: (orgId: string, accountId: string) =>
    request<null>(API.admin + '/orgs/' + encodeURIComponent(orgId) + '/members/' + encodeURIComponent(accountId),
      { method: 'DELETE' }),
  applyReset: (accountNo: string, querySecret: string) =>
    request<ResetApply>(API.auth + '/password-resets/apply', { method: 'POST', body: { accountNo, querySecret }, anonymous: true }),
  resetProgress: (requestNo: string, querySecret: string) =>
    request<ResetProgress>(API.auth + '/password-resets/' + encodeURIComponent(requestNo) + '/progress',
      { query: { querySecret }, anonymous: true }),
  verifyReset: (requestNo: string, querySecret: string, code: string) =>
    request<{ resetToken: string; expiresAt: number }>(API.auth + '/password-resets/' + encodeURIComponent(requestNo) + '/verify',
      { method: 'POST', body: { querySecret, code }, anonymous: true }),
  confirmReset: (resetToken: string, newPassword: string) =>
    request<null>(API.auth + '/password-resets/confirm', { method: 'POST', body: { resetToken, newPassword }, anonymous: true }),
  resetRequests: (page: PageQuery, status?: string) =>
    request<PageResult<ResetRequestView>>(API.admin + '/password-resets', { query: { ...page, ...(status ? { status } : {}) } }),
  approveReset: (requestNo: string) =>
    request<ResetRequestView>(API.admin + '/password-resets/' + encodeURIComponent(requestNo) + '/approve', { method: 'POST' }),
}

export interface SpaceNodeView {
  id: string; spaceCode: string; name: string; nodeType: string; parentId?: string
  buildingCode?: string; floorNo?: number; roomNumber?: string; capacity?: number
  enabled: boolean; children: SpaceNodeView[]
}
export const spaceApi = {
  tree: () => request<SpaceNodeView[]>(API.mobile + '/spaces/tree'),
  list: (page: PageQuery, filter: { parentId?: string; nodeType?: string; spaceCode?: string; building?: string; enabled?: boolean } = {}) =>
    request<PageResult<SpaceNodeView>>(API.admin + '/spaces', { query: { ...page, ...filter } }),
  create: (input: { spaceCode: string; name: string; nodeType: string; parentId?: string; buildingCode?: string; floorNo?: number; roomNumber?: string; capacity?: number }) =>
    request<SpaceNodeView>(API.admin + '/spaces', { method: 'POST', body: input }),
  update: (id: string, input: { name: string; capacity?: number; buildingCode?: string; floorNo?: number; roomNumber?: string }) =>
    request<SpaceNodeView>(API.admin + '/spaces/' + encodeURIComponent(id), { method: 'PUT', body: input }),
  setEnabled: (id: string, enabled: boolean) =>
    request<SpaceNodeView>(API.admin + '/spaces/' + encodeURIComponent(id) + '/enabled',
      { method: 'PATCH', body: { enabled } }),
}

export interface ParamView { key: string; value: string; description?: string; updatedAt: number }
export interface DictView { type: string; code: string; label: string; sortOrder: number; enabled: boolean; updatedAt: number }
export interface AuditView {
  id: string; actorId?: string; activeRole?: string; module: string; action: string
  bizId?: string; outcome: string; createdAt: number
}
export interface ImportBatchView {
  id: string; operatorId: string; bizType: string; status: string
  totalRows: number; errorDetail?: string; createdAt: number
}
export const systemApi = {
  dicts: (type: string) => request<DictView[]>(API.mobile + '/dicts/' + encodeURIComponent(type)),
  params: (key?: string) => request<ParamView[]>(API.admin + '/params', { query: key ? { key } : {} }),
  saveParam: (key: string, value: string, description?: string) =>
    request<ParamView>(API.admin + '/params', { method: 'POST', body: { key, value, description } }),
  adminDicts: (type?: string, code?: string) =>
    request<DictView[]>(API.admin + '/dicts', { query: { ...(type ? { type } : {}), ...(code ? { code } : {}) } }),
  saveDict: (input: { type: string; code: string; label: string; sortOrder?: number; enabled?: boolean }) =>
    request<DictView>(API.admin + '/dicts', { method: 'POST', body: input }),
  auditLogs: (page: PageQuery, filter: { actor?: string; action?: string; module?: string; from?: number; through?: number } = {}) =>
    request<PageResult<AuditView>>(API.admin + '/audit-logs', { query: { ...page, ...filter } }),
  importBatches: (page: PageQuery, filter: { bizType?: string; status?: string } = {}) =>
    request<PageResult<ImportBatchView>>(API.admin + '/import-batches', { query: { ...page, ...filter } }),
}
