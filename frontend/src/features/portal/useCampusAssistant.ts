import { computed, ref, watch } from 'vue'
import {
  assistantApi,
  scheduleImportApi,
  type AssistantActionCard,
  type AssistantActionResult,
  type AssistantResponse,
  type RoomSearch,
  type ScheduleImportConfirmOutcome,
  type ScheduleImportPreview,
} from '../../services/apiContracts'
import { realSession } from '../../services/realSession'

export interface AssistantTurn {
  id: string
  question: string
  result: AssistantResponse
  activeCard?: AssistantActionCard | null
  cardFields?: Record<string, unknown>
  cardState?: 'idle' | 'submitting' | 'confirmed' | 'cancelled' | 'error'
  cardError?: string
  cardResult?: AssistantActionResult | null
  importPreview?: ScheduleImportPreview | null
  importBusy?: boolean
  importError?: string
  importOutcome?: ScheduleImportConfirmOutcome | null
}

const sessionId = ref(crypto.randomUUID())
const turns = ref<AssistantTurn[]>([])
const busy = ref(false)
const error = ref('')
const feedbackBusy = ref('')
const feedbackSent = ref<string[]>([])
const feedbackError = ref('')
let generation = 0

// 切换身份或退出登录后自动隔离并清空会话
watch(
  () => `${realSession.value?.accountId ?? ''}:${realSession.value?.activeRole ?? ''}`,
  () => {
    resetSession()
  },
)

export function resetSession() {
  generation++
  sessionId.value = crypto.randomUUID()
  turns.value = []
  busy.value = false
  error.value = ''
  feedbackBusy.value = ''
  feedbackSent.value = []
  feedbackError.value = ''
}

function makeTurn(question: string, result: AssistantResponse): AssistantTurn {
  const card = result.actionCard ?? null
  return {
    id: crypto.randomUUID(),
    question,
    result,
    activeCard: card,
    cardFields: card ? { ...card.fields } : undefined,
    cardState: card ? 'idle' : undefined,
    cardError: '',
    cardResult: null,
    importPreview: null,
    importBusy: false,
    importError: '',
    importOutcome: null,
  }
}

export function useCampusAssistant() {
  const role = computed(() => realSession.value?.activeRole ?? 'student')

  const quickPrompts = computed(() => {
    const base = [
      '帮我找找空教室',
      '帮我订明天下午两点、能坐 30 人的教室',
      '我明天第一节在哪？',
      '三教 302 的投影仪坏了，帮我报修',
      '查一下我的办事进度',
    ]
    if (role.value === 'teacher') {
      base.splice(3, 0, '我要发布考勤', '我现在上传课表')
    } else if (role.value === 'student') {
      base.push('最近有什么校园活动')
    }
    return base
  })

  async function send(text: string, overrides?: Partial<RoomSearch>) {
    const q = text.trim()
    if (!q || busy.value) return false
    const run = ++generation
    busy.value = true
    error.value = ''
    try {
      const result = await assistantApi.query({ sessionId: sessionId.value, question: q, overrides })
      if (generation !== run) return false
      if (result.intent === 'CANCEL') {
        for (const turn of turns.value) {
          if (turn.cardState === 'idle' || turn.cardState === 'error') turn.cardState = 'cancelled'
          if (!turn.importBusy && !turn.importOutcome) {
            turn.importPreview = null
            if (turn.result.uiDirective) turn.result = { ...turn.result, uiDirective: null }
          }
        }
      }
      turns.value.push(makeTurn(q, result))
      return true
    } catch (e) {
      if (generation === run) error.value = e instanceof Error ? e.message : '请求失败，请稍后重试'
      return false
    } finally {
      if (generation === run) busy.value = false
    }
  }

  async function selectCandidate(
    turn: AssistantTurn,
    actionType: 'ROOM_BOOKING' | 'ACTIVITY_SIGNUP',
    targetId: string,
    params?: Record<string, unknown>,
  ) {
    error.value = ''
    try {
      const card = await assistantApi.prepareAction({
        sessionId: sessionId.value,
        actionType,
        targetId,
        params,
      })
      turn.activeCard = card
      turn.cardFields = { ...card.fields }
      turn.cardState = 'idle'
      turn.cardError = ''
      turn.cardResult = null
    } catch (e) {
      error.value = e instanceof Error ? e.message : '生成确认卡失败'
    }
  }

  async function confirmTurnCard(turn: AssistantTurn) {
    if (!turn.activeCard || turn.cardState === 'submitting') return
    turn.cardState = 'submitting'
    turn.cardError = ''
    try {
      const editable = Object.fromEntries(turn.activeCard.fieldSpecs
        .map(field => [field.name, turn.cardFields?.[field.name]])
        .filter(([, value]) => value !== undefined))
      const res = await assistantApi.confirmAction(
        turn.activeCard.ticket,
        editable,
        'ai-' + turn.activeCard.ticket,
      )
      turn.cardResult = res
      turn.cardState = 'confirmed'
    } catch (e) {
      turn.cardState = 'error'
      turn.cardError = e instanceof Error ? e.message : '提交失败，请检查内容后重试'
    }
  }

  async function cancelTurnCard(turn: AssistantTurn) {
    if (!turn.activeCard) return
    try {
      await assistantApi.cancelAction(turn.activeCard.ticket)
    } catch {
      // 忽略已过期票据的取消报错
    } finally {
      turn.cardState = 'cancelled'
    }
  }

  async function previewScheduleFile(turn: AssistantTurn, file: File) {
    turn.importBusy = true
    turn.importError = ''
    turn.importOutcome = null
    try {
      const meta = turn.result.uiDirective?.meta
      const semesterId = typeof meta?.semesterId === 'string' ? meta.semesterId : undefined
      turn.importPreview = await scheduleImportApi.preview(file, semesterId)
    } catch (e) {
      turn.importError = e instanceof Error ? e.message : '课表文件预检失败'
    } finally {
      turn.importBusy = false
    }
  }

  async function confirmScheduleImport(turn: AssistantTurn, reason?: string) {
    if (!turn.importPreview || turn.importBusy) return
    turn.importBusy = true
    turn.importError = ''
    try {
      turn.importOutcome = await scheduleImportApi.confirm(turn.importPreview.batchId, reason)
    } catch (e) {
      turn.importError = e instanceof Error ? e.message : '课表导入提交失败'
    } finally {
      turn.importBusy = false
    }
  }

  async function downloadScheduleTemplate(semesterId?: string) {
    const blob = await scheduleImportApi.template(semesterId)
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'schedule-import-template.xlsx'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
  }

  async function reportFeedback(qaId: string, rating: 'HELPFUL' | 'UNHELPFUL') {
    if (feedbackBusy.value || feedbackSent.value.includes(qaId)) return
    feedbackBusy.value = qaId
    feedbackError.value = ''
    try {
      await assistantApi.feedback(qaId, rating)
      feedbackSent.value.push(qaId)
    } catch (e) {
      feedbackError.value = e instanceof Error ? e.message : '反馈提交失败'
    } finally {
      feedbackBusy.value = ''
    }
  }

  return {
    sessionId,
    turns,
    busy,
    error,
    feedbackBusy,
    feedbackSent,
    feedbackError,
    role,
    quickPrompts,
    resetSession,
    send,
    selectCandidate,
    confirmTurnCard,
    cancelTurnCard,
    previewScheduleFile,
    confirmScheduleImport,
    downloadScheduleTemplate,
    reportFeedback,
  }
}
