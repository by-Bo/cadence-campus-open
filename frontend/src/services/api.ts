/** Shared HTTP transport for real backend calls. Demo stores remain separate. */
export interface Result<T> {
  code: string
  message: string
  data: T
  traceId?: string
  timestamp: number
}

export interface PageQuery { page: number; size: number }
export interface PageResult<T> { items: T[]; total: number; page: number; size: number }

export class ApiError<T = unknown> extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string,
    public readonly data?: T,
    public readonly traceId?: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

const SESSION_KEY = 'cadence.api.accessToken'
let revision = 0
let token: string | null = typeof sessionStorage === 'undefined' ? null : sessionStorage.getItem(SESSION_KEY)

export function setAccessToken(value: string) {
  if (!value.trim()) throw new Error('访问凭证不能为空')
  token = value
  revision++
  if (typeof sessionStorage !== 'undefined') sessionStorage.setItem(SESSION_KEY, value)
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('campus:session-changed'))
}

export function clearAccessToken() {
  token = null
  revision++
  if (typeof sessionStorage !== 'undefined') sessionStorage.removeItem(SESSION_KEY)
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent('campus:session-changed'))
}

export function hasAccessToken() { return token !== null }

type QueryValue = string | number | boolean | null | undefined
export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  query?: Record<string, QueryValue>
  body?: unknown
  idempotencyKey?: string
  anonymous?: boolean
  timeoutMs?: number
  signal?: AbortSignal
  responseType?: 'json' | 'blob'
}

function apiUrl(path: string, query?: RequestOptions['query']) {
  if (!path.startsWith('/api/') || path.includes('\\') || path.includes('#') || path.includes('?')) {
    throw new Error('API 路径必须为独立的 /api/ 相对路径')
  }
  // Packaged backend WAR may be deployed under a non-root servlet context.
  const context = window.location.pathname.match(/^(.*)\/campus-ui(?:\/|$)/)?.[1] ?? ''
  const url = new URL(context + path, window.location.origin)
  if (url.origin !== window.location.origin || !url.pathname.startsWith(context + '/api/')) throw new Error('无效 API 路径')
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== null) url.searchParams.set(key, String(value))
  }
  return url.pathname + url.search
}

function isEnvelope(value: unknown): value is Result<unknown> {
  return typeof value === 'object' && value !== null &&
    'code' in value && typeof value.code === 'string' &&
    'message' in value && typeof value.message === 'string' &&
    'data' in value && 'timestamp' in value && typeof value.timestamp === 'number'
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const url = apiUrl(path, options.query)
  const snapshot = revision
  const accessToken = options.anonymous ? null : token
  const headers = new Headers({ Accept: 'application/json' })
  if (accessToken) headers.set('Authorization', 'Bearer ' + accessToken)
  if (options.idempotencyKey) headers.set('Idempotency-Key', options.idempotencyKey)
  let body: BodyInit | undefined
  if (options.body instanceof FormData) body = options.body
  else if (options.body !== undefined) {
    headers.set('Content-Type', 'application/json')
    body = JSON.stringify(options.body)
  }
  const controller = new AbortController()
  const cancel = () => controller.abort()
  const timeout = options.timeoutMs ?? 15000
  if (!Number.isFinite(timeout) || timeout <= 0) throw new Error('timeoutMs 必须为正数')
  const timer = setTimeout(cancel, timeout)
  if (options.signal?.aborted) cancel()
  options.signal?.addEventListener('abort', cancel, { once: true })
  try {
    const response = await fetch(url, {
      method: options.method ?? 'GET',
      headers, body, signal: controller.signal, credentials: 'same-origin', redirect: 'error',
    })
    if (response.ok && options.responseType === 'blob') {
      const blob = await response.blob()
      if (revision !== snapshot) throw new ApiError(0, 'SESSION_CHANGED', '身份已切换，请重新请求')
      return blob as T
    }
    let payload: unknown
    try { payload = await response.json() } catch { payload = undefined }
    if (controller.signal.aborted) throw new Error('Request aborted')
    const traceId = response.headers.get('X-Trace-Id') ?? (isEnvelope(payload) ? payload.traceId : undefined)
    if (revision !== snapshot) {
      throw new ApiError(0, 'SESSION_CHANGED', '身份已切换，请重新请求', undefined, traceId)
    }
    if (response.status === 401 && !options.anonymous && accessToken) {
      clearAccessToken()
      window.dispatchEvent(new CustomEvent('campus:session-expired'))
    }
    if (isEnvelope(payload)) {
      if (!response.ok || payload.code !== 'OK') {
        throw new ApiError(response.status, payload.code, payload.message, payload.data, traceId)
      }
      return payload.data as T
    }
    throw new ApiError(response.status, 'SYS_INVALID_RESPONSE', '服务端响应格式不正确', undefined, traceId)
  } catch (error) {
    if (error instanceof ApiError) throw error
    if (options.signal?.aborted) throw new ApiError(0, 'CLIENT_CANCELLED', '请求已取消')
    if (controller.signal.aborted) throw new ApiError(0, 'CLIENT_TIMEOUT', '请求超时，请核对处理结果')
    throw new ApiError(0, 'CLIENT_NETWORK_ERROR', '网络连接失败，请稍后重试')
  } finally {
    clearTimeout(timer)
    options.signal?.removeEventListener('abort', cancel)
  }
}
