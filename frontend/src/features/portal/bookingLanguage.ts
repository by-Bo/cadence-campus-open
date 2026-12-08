import { addDays, clock, monday, TODAY } from '../../services/time'

const numeral = '[0-9零〇一二两三四五六七八九十百]+'
const digits = '零一二三四五六七八九'

function number(text: string): number {
  if (/^\d+(?:\.\d+)?$/.test(text)) return Number(text)
  const value = text.replaceAll('两', '二').replaceAll('〇', '零')
  for (const [unit, multiplier] of [['百', 100], ['十', 10]] as const) {
    const index = value.indexOf(unit)
    if (index >= 0) {
      const lead = value.slice(0, index)
      const rest = value.slice(index + 1)
      return (lead ? number(lead) : 1) * multiplier + (rest ? number(rest) : 0)
    }
  }
  if (!/^[零一二三四五六七八九]+$/.test(value)) return NaN
  return Number([...value].map(char => digits.indexOf(char)).join(''))
}

const daypart = '(上午|早上|中午|下午|傍晚|晚上)?'

function startTime(text: string) {
  const digital = text.match(new RegExp('(?<![0-9])' + daypart + '\\s*([01]?\\d|2[0-3])[:：]([0-5]\\d)(?!\\d)'))
  const spoken = text.match(new RegExp(daypart + '\\s*(' + numeral + ')\\s*(?:点|时(?!间))\\s*(?:(半|一刻|三刻)|(' + numeral + ')\\s*分(?!钟))?'))
  const match = digital ?? spoken
  if (!match) return undefined
  const [, part, hour, value, minute] = match
  let hh = number(hour!)
  const mm = digital ? Number(value) : value ? ({ 半: 30, 一刻: 15, 三刻: 45 }[value] ?? NaN) : minute ? number(minute) : 0
  if (hh < 12 && part && ['中午', '下午', '傍晚', '晚上'].includes(part)) hh += 12
  return hh >= 0 && hh < 24 && mm >= 0 && mm < 60 ? clock(hh * 60 + mm) : undefined
}

export function parseBookingTurn(raw: string) {
  const text = raw.normalize('NFKC')
  const count = text.match(new RegExp('(' + numeral + ')\\s*(?:个\\s*)?人'))
  const half = text.match(new RegExp('(' + numeral + ')\\s*个?半\\s*小时|(' + numeral + ')\\s*个?小时半'))
  const hours = text.match(new RegExp('(\\d+(?:\\.\\d+)?|' + numeral + ')\\s*(?:个\\s*)?小时(?:\\s*(' + numeral + ')\\s*分钟)?'))
  const minutes = text.match(new RegExp('(' + numeral + ')\\s*分钟'))
  const duration = half ? number((half[1] ?? half[2])!) * 60 + 30
    : hours ? number(hours[1]!) * 60 + (hours[2] ? number(hours[2]) : 0)
    : /半[个\s]*小时/.test(text) ? 30
    : minutes ? number(minutes[1]!) : undefined
  const exact = text.match(/\d{4}-\d{2}-\d{2}/)
  const weekday = text.match(/(下周|下星期|本周|这周|星期|周)([一二三四五六日天])/)
  let date = exact?.[0]
  if (!date) {
    if (text.includes('后天')) date = addDays(TODAY, 2)
    else if (text.includes('明天')) date = addDays(TODAY, 1)
    else if (text.includes('今天')) date = TODAY
    else if (weekday) {
      const offset = '一二三四五六日'.indexOf(weekday[2]!.replace('天', '日'))
      date = addDays(monday(TODAY), offset + (weekday[1]!.startsWith('下') ? 7 : 0))
      if (date < TODAY && ['周', '星期'].includes(weekday[1]!)) date = addDays(date, 7)
    }
  }
  return {
    date,
    start: startTime(text),
    duration: Number.isFinite(duration) ? duration : undefined,
    people: count ? number(count[1]!) : undefined,
    projector: /投影/.test(text) ? !/(?:不用|不需要|不要|无需|不要求)\s*投影/.test(text) : undefined,
  }
}
