import { computed, ref } from 'vue'
import { identity, readLocal, audit, type Role } from '../../platform'

type PublicationStatus = 'draft' | 'published' | 'withdrawn'
export interface Publication {
  id: string
  kind: 'notice' | 'guide'
  title: string
  department: string
  audience: Role | 'all'
  body: string
  version: number
  at: string
  status: PublicationStatus
  topic?: 'reservation'
}
export interface AssistantFeedback { id: string; question: string; actor: string; at: string; source?: string; role?: Role; retest?: string; resolved?: boolean }
export interface DictionaryEntry { id: string; category: string; code: string; name: string; enabled: boolean }
const seedDate = '2026-11-25T08:00:00+08:00'
export function stored<T>(key: string, fallback: T) {
  const value = ref(readLocal(key, fallback))
  const publish = (next: T) => {
    localStorage.setItem(key, JSON.stringify(next))
    value.value = next as typeof value.value
  }
  window.addEventListener('storage', event => {
    if (event.key === key || event.key === null) value.value = readLocal(key, fallback) as typeof value.value
  })
  return { value, publish, read: () => readLocal(key, fallback) }
}

const publications = stored<Publication[]>('cadence.portal.publications', [
  { id: 'N-01', kind: 'notice', title: '教三楼研讨教室开放通知', department: '资源服务中心', audience: 'all', body: '教三楼研讨教室开放预约。请通过校园平台查询可用教室和时段，按凭证指引完成现场核销。', version: 1, status: 'published', at: seedDate },
  { id: 'G-01', kind: 'guide', title: '研讨教室预约与核销指南', department: '资源服务中心', audience: 'all', body: '第一条　学生可在场地预约中查看教室的容量、设备和可用时段。\n第二条　需审核的场地须提交申请，审核通过后方可使用。开放自动通过的场地以预约确认页为准。\n第三条　到场后向值班人员出示预约凭证，完成核销。', version: 1, status: 'published', at: seedDate, topic: 'reservation' },
])
export const publicationVersions = publications.value
export const latestPublications = computed(() => latest(publicationVersions.value))
export const livePublications = computed(() => latest(publicationVersions.value.filter(entry => entry.status !== 'draft')).filter(entry => entry.status === 'published'))
export const visiblePublications = computed(() => livePublications.value.filter(entry => authorized(entry, identity.value.role)))
export const postedAnnouncements = computed(() => visiblePublications.value.filter(entry => entry.kind === 'notice'))
export function getReservationSource(role: Role) {
  return livePublications.value.find(entry =>
    authorized(entry, role) && entry.kind === 'guide' && entry.topic === 'reservation' && entry.body.split('\n')[1]?.trim(),
  )
}
export const reservationSource = computed(() => getReservationSource(identity.value.role))
export function sourceLink(entry: Publication) { return { path: '/p/M08', query: { id: entry.id, clause: '2' }, hash: '#clause-2' } }
function authorized(entry: Publication, role: Role) {
  return entry.status === 'published' && (entry.audience === 'all' || entry.audience === role)
}
function latest(items: Publication[]) {
  return [...new Map(items.map(entry => [entry.id, entry])).values()].sort((a, b) => b.at.localeCompare(a.at))
}
export function savePublication(input: Publication, status: PublicationStatus) {
  const items = publications.read()
  const previous = latest(items).find(entry => entry.id === input.id)
  if (status === 'withdrawn' && latest(items.filter(entry => entry.status !== 'draft')).find(entry => entry.id === input.id)?.status !== 'published') return
  const entry = { ...input, version: (previous?.version ?? 0) + 1, status, at: new Date().toISOString() }
  publications.publish([...items, entry])
  audit(({ draft: '保存草稿', published: '发布内容', withdrawn: '撤回内容' })[status], entry.title + ' · v' + entry.version)
}

const feedback = stored<AssistantFeedback[]>('cadence.portal.feedback', [])
export const assistantFeedback = feedback.value
export function reportQuestion(question: string, source?: string) {
  const items = feedback.read()
  if (items.some(entry => entry.question === question && entry.actor === identity.value.id && !entry.resolved)) return
  feedback.publish([{ id: crypto.randomUUID(), question, actor: identity.value.id, role: identity.value.role, at: new Date().toISOString(), source }, ...items])
  audit('提交助手反馈', question)
}
export function updateQuestion(entry: AssistantFeedback, patch: Partial<AssistantFeedback>) {
  feedback.publish(feedback.read().map(item => item.id === entry.id ? { ...item, ...patch } : item))
  audit(patch.resolved ? '处理助手反馈' : '复测助手问题', entry.question)
}

export const defaultParameters = {
  reviewTTLMinutes: 120, checkinGraceMinutes: 15, repairAutoConfirmDays: 3,
  repairRepeatThreshold: 3, repairWindowDays: 7, assistantQueryFailure: false,
}
const parameters = stored('cadence.portal.parameters', defaultParameters)
export const portalParameters = parameters.value
export function saveParameters(input: typeof defaultParameters) {
  parameters.publish({ ...input })
  audit('更新系统参数', '预约审核、核销宽限、报修时限及助手故障演示')
}

const dictionary = stored<DictionaryEntry[]>('cadence.portal.dictionary', [
  { id: 'D-01', category: '场地设备', code: 'projector', name: '投影', enabled: true },
  { id: 'D-02', category: '场地设备', code: 'whiteboard', name: '白板', enabled: true },
])
export const dictionaryEntries = dictionary.value
export function saveDictionary(entry: DictionaryEntry) {
  const items = dictionary.read()
  const known = items.some(item => item.id === entry.id)
  if (items.some(item => item.id !== entry.id && item.code === entry.code && item.category === entry.category)) return false
  dictionary.publish(known ? items.map(item => item.id === entry.id ? { ...entry } : item) : [...items, { ...entry }])
  audit('更新数据字典', entry.category + ' / ' + entry.name)
  return true
}
