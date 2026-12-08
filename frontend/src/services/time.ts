export const TODAY = '2026-11-25'
export const LAST_DAY = '2026-12-09'
export const NOW = 860
export const OPEN = 480
export const CLOSE = 1260
export function clock(minutes: number) {
  return [Math.floor(minutes / 60), minutes % 60].map(n => String(n).padStart(2, '0')).join(':')
}
export function addDays(date: string, count: number) {
  const day = new Date(date + 'T12:00:00Z')
  day.setUTCDate(day.getUTCDate() + count)
  return day.toISOString().slice(0, 10)
}
export function isDate(date: string) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return false
  const value = new Date(date + 'T12:00:00Z')
  return Number.isFinite(value.getTime()) && value.toISOString().slice(0, 10) === date
}
export function dayLabel(date: string, options: Intl.DateTimeFormatOptions = { month: 'long', day: 'numeric', weekday: 'short' }) {
  if (!isDate(date)) return '请选择日期'
  return new Intl.DateTimeFormat('zh-CN', { ...options, timeZone: 'UTC' }).format(new Date(date + 'T12:00:00Z'))
}
export function monday(date: string) {
  return addDays(date, -((new Date(date + 'T12:00:00Z').getUTCDay() + 6) % 7))
}

export function campusDate() {
  return new Intl.DateTimeFormat('sv-SE', {
    timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(new Date())
}
