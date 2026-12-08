import { useRoute, useRouter } from 'vue-router'
import { computed, ref, type Ref } from 'vue'
import { ApiError } from '../../services/api'

export const LEAVE_STATUSES = [
  { value: '', label: '全部状态' },
  { value: 'PENDING', label: '待审批' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'CLOSE_PENDING', label: '待销假确认' },
  { value: 'CLOSED', label: '已销假' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'WITHDRAWN', label: '已撤回' },
  { value: 'EXPIRED', label: '已过期' },
]

export const FEEDBACK_STATUSES = [
  { value: '', label: '全部状态' },
  { value: 'SUBMITTED', label: '待处理' },
  { value: 'ASSIGNED', label: '已分派' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'REPLIED', label: '已回复' },
  { value: 'RATED', label: '已评价' },
  { value: 'CLOSED', label: '已关闭' },
]

const pad = (n: number) => String(n).padStart(2, '0')

export function fmtDateTime(value?: number | null) {
  if (!value) return '—'
  const d = new Date(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function fmtDay(value?: number | null) {
  if (!value) return '—'
  const d = new Date(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function toInputValue(ms: number) {
  const d = new Date(ms)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function fromInputValue(value: string) {
  const time = new Date(value).getTime()
  return Number.isFinite(time) ? time : null
}

export function todayInput(offsetDays = 0, hour = 8) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  d.setHours(hour, 0, 0, 0)
  return toInputValue(d.getTime())
}

export function isoDay(offsetDays = 0) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function minutesOfDay(value?: number | null) {
  if (!value) return ''
  const d = new Date(value)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function durationText(startsAt: number, endsAt: number) {
  const hours = Math.max(0, (endsAt - startsAt) / 3600000)
  return `${Math.round(hours * 10) / 10} 小时`
}

export function statusTone(status?: string | null) {
  switch (status) {
    case 'PENDING':
    case 'SUBMITTED':
      return 'warn'
    case 'APPROVED':
    case 'ASSIGNED':
    case 'PROCESSING':
      return 'info'
    case 'CLOSE_PENDING':
    case 'REPLIED':
      return 'attention'
    case 'CLOSED':
    case 'CLOSED_LEAVE':
    case 'RATED':
      return 'ok'
    case 'REJECTED':
    case 'EXPIRED':
      return 'risk'
    default:
      return 'neutral'
  }
}

export function percentText(value?: number | string | null) {
  if (value === null || value === undefined || value === '') return '—'
  const num = typeof value === 'string' ? Number(value) : value
  if (!Number.isFinite(num)) return '—'
  return `${(num * 100).toFixed(1)}%`
}

export function errorText(error: unknown) {
  if (error instanceof ApiError) {
    if (error.status === 401 || error.code.startsWith('AUTH_')) {
      return `当前身份未接入认证链（${error.code}）：后端未返回登录态，请由 A 完成统一认证后重试。`
    }
    if (error.status === 403 || error.code === 'AUTH_FORBIDDEN') return `没有该操作的权限（${error.code}）：${error.message}`
    if (error.status === 0) return `${error.message}（请确认后端已启动）`
    return `${error.message}（${error.code}）`
  }
  return error instanceof Error ? error.message : String(error)
}

/** Subscribe to a page's `?id=` query so detail pages survive router navigation. */
export function useQueryId() {
  const route = useRoute()
  return computed(() => String(route.query.id ?? '').trim())
}

export function useRouterLink() {
  const router = useRouter()
  return {
    go(code: string, query: Record<string, string> = {}) {
      router.push({ path: '/p/' + code, query })
    },
    here(query: Record<string, string>) {
      router.replace({ path: router.currentRoute.value.path, query })
    },
  }
}

export interface LoaderState<T> {
  data: Ref<T | null>
  error: Ref<string>
  loading: Ref<boolean>
  reload: () => Promise<void>
}

/** Minimal loading state with explicit error text (never fake data). */
export function useLoader<T>(load: () => Promise<T>, options: { immediate?: boolean } = {}): LoaderState<T> {
  const data = ref<T | null>(null) as Ref<T | null>
  const error = ref('')
  const loading = ref(false)
  const reload = async () => {
    loading.value = true
    error.value = ''
    try {
      data.value = await load()
    } catch (e) {
      data.value = null
      error.value = errorText(e)
    } finally {
      loading.value = false
    }
  }
  if (options.immediate !== false) void reload()
  return { data, error, loading, reload }
}

export function debounceKey() {
  return typeof crypto !== 'undefined' && crypto.randomUUID ? crypto.randomUUID() : String(Date.now()) + Math.random()
}
