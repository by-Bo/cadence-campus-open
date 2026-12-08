import { request, type PageResult } from '../../services/api'

export type MetricState = 'OK' | 'NO_DATA' | 'OK_ESTIMATED'

export interface MetricCard {
  code: string
  name: string
  numerator: number | null
  denominator: number | null
  value: number | null
  unit: string
  state: MetricState
  formula?: string | null
}

export interface OverviewView {
  from: string
  through: string
  spaceId?: string | null
  days: number
  metrics: MetricCard[]
}

export interface DrilldownRow {
  id: string
  spaceId?: string | null
  spaceName?: string | null
  bizDate?: string | null
  dimension?: string | null
  status?: string | null
  minutes?: number | null
  occurredAt?: number | null
  detail?: string | null
}

export interface AlertView {
  code: string
  level: string
  spaceId?: string | null
  spaceName?: string | null
  categoryCode?: string | null
  count: number
  windowFrom: string
  windowTo: string
  message: string
}

export interface AlertBoard {
  from: string
  through: string
  alerts: AlertView[]
}

export const analyticsApi = {
  overview(query: { from?: string; through?: string; spaceId?: string } = {}) {
    return request<OverviewView>('/api/admin/analytics/overview', { query: { ...query } })
  },
  drilldown(query: { metricCode: string; from?: string; through?: string; spaceId?: string; page?: number; size?: number }) {
    return request<PageResult<DrilldownRow>>('/api/admin/analytics/drilldown', { query: { ...query } })
  },
  alerts(query: { from?: string; through?: string; spaceId?: string } = {}) {
    return request<AlertBoard>('/api/admin/analytics/alerts', { query: { ...query } })
  },
}

export const METRIC_UNIT: Record<string, string> = { MINUTES: '分钟', RATIO: '%', HOURS: '小时' }
