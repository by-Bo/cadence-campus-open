<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import { useRouter, type RouteLocationRaw } from 'vue-router'
import { Upload, Download, CheckCircle2, AlertTriangle, Calendar, Building2, Wrench, FileText, Sparkles } from 'lucide-vue-next'
import { clock } from '../../services/time'
import { realModuleEnabled } from '../../services/integrationMode'
import { useCampusAssistant, type AssistantTurn } from './useCampusAssistant'

const props = defineProps<{ embedded?: boolean }>()
const emit = defineEmits<{ navigate: [] }>()

const router = useRouter()
const {
  turns,
  busy,
  error,
  feedbackBusy,
  feedbackSent,
  feedbackError,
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
} = useCampusAssistant()

const question = ref('')
const listRef = ref<HTMLElement>()
const fileInputMap = new Map<string, HTMLInputElement>()
const importReasons = ref<Record<string, string>>({})

watch(
  () => turns.value.length,
  async () => {
    await nextTick()
    if (listRef.value) {
      listRef.value.scrollTop = listRef.value.scrollHeight
    }
  },
)

async function submitQuestion(text = question.value) {
  const ok = await send(text)
  if (ok) question.value = ''
}

function openFilePicker(turnId: string) {
  fileInputMap.get(turnId)?.click()
}

function setFileInput(turnId: string, el: unknown) {
  if (el instanceof HTMLInputElement) fileInputMap.set(turnId, el)
  else fileInputMap.delete(turnId)
}

async function onFilePicked(turn: AssistantTurn, event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  await previewScheduleFile(turn, file)
}

function goRoute(path: RouteLocationRaw) {
  emit('navigate')
  void router.push(path)
}

function openTimetable(meta?: Record<string, unknown>) {
  goRoute({
    path: '/p/M09',
    query: {
      date: typeof meta?.date === 'string' ? meta.date : undefined,
      semester: typeof meta?.semesterId === 'string' ? meta.semesterId : undefined,
    },
  })
}

function fieldStr(turn: AssistantTurn, name: string): string {
  const v = turn.cardFields?.[name]
  return v == null ? '' : String(v)
}

function fieldBool(turn: AssistantTurn, name: string): boolean {
  return Boolean(turn.cardFields?.[name])
}

function setFieldValue(turn: AssistantTurn, name: string, value: unknown) {
  if (!turn.cardFields) turn.cardFields = {}
  turn.cardFields[name] = value
}

function conflictDimLabel(dim: string) {
  if (dim === 'TEACHER') return '教师冲突'
  if (dim === 'ROOM') return '教室冲突'
  if (dim === 'CLASS') return '教学班冲突'
  return '冲突'
}

function intentLabel(intent?: string | null) {
  switch (intent) {
    case 'ROOM_SEARCH': return '空教室查询'
    case 'ROOM_BOOKING': return '教室预约'
    case 'TIMETABLE_QUERY': return '个人课表'
    case 'SCHEDULE_IMPORT': return '课表上传'
    case 'ATTENDANCE_PUBLISH': return '发布考勤'
    case 'REPAIR_CREATE': return '校园报修'
    case 'LEAVE_CREATE': return '请假申请'
    case 'ACTIVITY_LIST':
    case 'ACTIVITY_SIGNUP': return '校园活动'
    case 'PROGRESS_QUERY': return '办事进度'
    default: return '制度问答'
  }
}
</script>

<template>
  <div class="hub-root" :class="{ 'hub-embedded': props.embedded }">
    <div class="hub-toolbar">
      <span class="hub-badge"><Sparkles :size="14" /> 节律 AI · 全站办事入口</span>
      <button type="button" class="hub-ghost-btn" @click="resetSession">新对话</button>
    </div>

    <div ref="listRef" class="hub-stream">
      <div v-if="!turns.length" class="hub-welcome">
        <p class="hub-welcome-title">说一句话，直接查数据、打开上传入口，或把申请填好等你确认。</p>
        <div class="hub-chips">
          <button
            v-for="prompt in quickPrompts"
            :key="prompt"
            type="button"
            class="hub-chip"
            :disabled="busy"
            @click="submitQuestion(prompt)"
          >
            {{ prompt }}
          </button>
        </div>
      </div>

      <article v-for="turn in turns" :key="turn.id" class="hub-turn">
        <div class="hub-user-bubble">
          <span>{{ turn.question }}</span>
        </div>

        <div class="hub-bot-bubble">
          <div class="hub-bot-meta">
            <strong>节律 AI</strong>
            <span class="hub-intent-tag">{{ intentLabel(turn.result.intent) }}</span>
            <span v-if="turn.result.mode === 'DEGRADED'" class="hub-warn-tag">本地规则模式</span>
          </div>

          <p v-if="turn.result.answer" class="hub-answer">{{ turn.result.answer }}</p>
          <p v-for="w in (turn.result.warnings ?? [])" :key="w" class="hub-warning" role="status">{{ w }}</p>

          <div v-if="turn.result.uiDirective?.type === 'CHOOSE_ROOM_FLOOR' && turn.id === turns.at(-1)?.id" class="hub-chips">
            <button
              v-for="option in turn.result.uiDirective.options"
              :key="option.value"
              type="button"
              class="hub-chip"
              :disabled="busy"
              @click="submitQuestion(option.value)"
            >
              {{ option.label }}
            </button>
          </div>

          <!-- 1. 空教室候选列表 -->
          <div v-if="turn.result.availableRooms?.length" class="hub-card-list">
            <div v-for="(item, idx) in turn.result.availableRooms" :key="item.room.id" class="hub-item-card">
              <div class="hub-item-head">
                <strong><Building2 :size="14" /> 第 {{ idx + 1 }} 间 · {{ item.room.name }}</strong>
                <span class="hub-cap">{{ item.room.capacity }} 座</span>
              </div>
              <p class="hub-item-sub">{{ item.room.location }} · {{ item.room.equipment.join('、') || '标准教室' }}</p>
              <div class="hub-slots-row">
                <span
                  v-for="seg in item.segments.filter(s => s.kind === 'free')"
                  :key="seg.start"
                  class="hub-slot-pill"
                >
                  {{ clock(seg.start) }}–{{ clock(seg.end) }} 空闲
                </span>
              </div>
              <div class="hub-item-actions">
                <button
                  type="button"
                  class="hub-primary-sm"
                  @click="selectCandidate(turn, 'ROOM_BOOKING', item.room.id)"
                >
                  选定并预约
                </button>
              </div>
            </div>
          </div>

          <!-- 2. 个人课表卡片 -->
          <div v-if="turn.result.timetable?.length" class="hub-card-list">
            <div v-for="course in turn.result.timetable" :key="course.id" class="hub-item-card">
              <div class="hub-item-head">
                <strong><Calendar :size="14" /> {{ course.courseName }}</strong>
                <span class="hub-cap">{{ course.periodName || (course.periodNo ? `第${course.periodNo}节` : '') }}</span>
              </div>
              <p class="hub-item-sub">
                {{ course.bizDate }} · {{ course.startTime }}–{{ course.endTime }} · 教室：{{ course.roomName || '待定' }}
              </p>
              <p v-if="course.teacherName" class="hub-item-sub">任课教师：{{ course.teacherName }}（{{ course.classCode }}）</p>
            </div>
          </div>

          <!-- 3. 校园活动卡片 -->
          <div v-if="turn.result.activities?.length" class="hub-card-list">
            <div v-for="act in turn.result.activities" :key="act.activityId" class="hub-item-card">
              <div class="hub-item-head">
                <strong>第 {{ act.index }} 场 · {{ act.title }}</strong>
                <span class="hub-cap">余位 {{ act.remainQuota }}/{{ act.quota }}</span>
              </div>
              <p class="hub-item-sub">{{ act.date }} {{ act.timeRange }} · {{ act.location }}</p>
              <div class="hub-item-actions">
                <span v-if="act.signedUp" class="hub-done-tag">已报名</span>
                <button
                  v-else
                  type="button"
                  class="hub-primary-sm"
                  :disabled="act.remainQuota <= 0"
                  @click="selectCandidate(turn, 'ACTIVITY_SIGNUP', act.activityId)"
                >
                  {{ act.remainQuota > 0 ? '报名参加' : '名额已满' }}
                </button>
              </div>
            </div>
          </div>

          <!-- 4. 统一办事进度卡片 -->
          <div v-if="turn.result.progressItems?.length" class="hub-card-list">
            <div v-for="item in turn.result.progressItems" :key="item.category + item.bizId" class="hub-item-card">
              <div class="hub-item-head">
                <strong>{{ item.categoryLabel }} · {{ item.title }}</strong>
                <span class="hub-status-pill">{{ item.statusLabel }}</span>
              </div>
              <p class="hub-item-sub">编号：{{ item.bizId }} · {{ item.time }}</p>
              <p v-if="item.detail" class="hub-item-sub">{{ item.detail }}</p>
              <div class="hub-item-actions">
                <button type="button" class="hub-link-btn" @click="goRoute(item.route)">查看详情 →</button>
              </div>
            </div>
          </div>

          <div v-if="turn.result.uiDirective?.type === 'OPEN_TIMETABLE'" class="hub-item-actions">
            <button type="button" class="hub-primary-sm" @click="openTimetable(turn.result.uiDirective.meta)">
              <Calendar :size="15" aria-hidden="true"/> {{ turn.result.uiDirective.title }}
            </button>
          </div>
          <div v-if="turn.result.uiDirective?.type === 'OPEN_ATTENDANCE_PUBLISH'" class="hub-item-actions">
            <button type="button" class="hub-primary-sm"
              @click="goRoute({path: '/p/M13', query: { date: String(turn.result.uiDirective?.meta?.date ?? '') }})">
              {{ turn.result.uiDirective.title }}
            </button>
          </div>
          <!-- 5. 聊天内课表上传与冲突预检（教师权限） -->
          <div v-if="turn.result.uiDirective?.type === 'OPEN_FILE_PICKER'" class="hub-upload-box">
            <div class="hub-item-head">
              <strong><Upload :size="14" /> {{ turn.result.uiDirective.title }}</strong>
            </div>
            <p class="hub-item-sub">{{ turn.result.uiDirective.hint }}</p>
            <input
              :ref="el => setFileInput(turn.id, el)"
              type="file"
              accept=".xlsx,.xls"
              class="sr-only"
              @change="onFilePicked(turn, $event)"
            >
            <div class="hub-item-actions">
              <button type="button" class="hub-primary-sm" :disabled="turn.importBusy" @click="openFilePicker(turn.id)">
                {{ turn.importBusy ? '解析预检中…' : '选择课表 Excel 文件' }}
              </button>
              <button
                type="button"
                class="hub-ghost-btn"
                @click="downloadScheduleTemplate(typeof turn.result.uiDirective?.meta?.semesterId === 'string' ? turn.result.uiDirective.meta.semesterId : undefined)"
              >
                <Download :size="13" /> 下载模板
              </button>
            </div>
            <p v-if="turn.importError" class="hub-err" role="alert">{{ turn.importError }}</p>

            <!-- 预检结果卡片 -->
            <div v-if="turn.importPreview" class="hub-preview-card">
              <div class="hub-item-head">
                <strong>预检报告 · {{ turn.importPreview.fileName }}</strong>
                <span class="hub-status-pill" :class="{ 'pill-warn': turn.importPreview.approvalMode === 'REVIEW_REQUIRED' }">
                  {{ turn.importPreview.approvalMode === 'DIRECT' ? '可直接导入' : '需教务审核' }}
                </span>
              </div>
              <p class="hub-item-sub">
                学期：{{ turn.importPreview.semesterName || '当前学期' }} · 共 {{ turn.importPreview.totalRows }} 行（通过 {{ turn.importPreview.validRows }} 行 / 异常 {{ turn.importPreview.invalidRows }} 行，合计 {{ turn.importPreview.totalSessions }} 次课）
              </p>
              <p class="hub-item-sub">权限规则判定：{{ turn.importPreview.approvalReason }}</p>

              <div v-if="turn.importPreview.scope.length" class="hub-scope-list">
                <div v-for="s in turn.importPreview.scope" :key="s.teachingClassId" class="hub-scope-row">
                  <span>{{ s.classCode }} · {{ s.courseName }}</span>
                  <span>{{ s.sessionCount }} 次课 · {{ s.ownClass ? '本人任课' : '跨班(需审)' }}</span>
                </div>
              </div>

              <div v-if="turn.importPreview.conflicts.length" class="hub-conflict-box">
                <strong><AlertTriangle :size="14" /> 发现 {{ turn.importPreview.conflicts.length }} 处时间冲突（已阻断导入）：</strong>
                <ul>
                  <li v-for="(c, ci) in turn.importPreview.conflicts" :key="ci">
                    第 {{ c.row }} 行 [{{ conflictDimLabel(c.dimension) }}]：{{ c.message }}
                  </li>
                </ul>
              </div>

              <div v-if="turn.importPreview.issues.filter(i => !i.code.startsWith('CONFLICT_')).length" class="hub-conflict-box">
                <strong>其他校验异常：</strong>
                <ul>
                  <li v-for="(iss, ii) in turn.importPreview.issues.filter(i => !i.code.startsWith('CONFLICT_'))" :key="ii">
                    {{ iss.row > 0 ? `第 ${iss.row} 行：` : '' }}{{ iss.message }}
                  </li>
                </ul>
              </div>

              <div v-if="turn.importPreview.canConfirm && !turn.importOutcome" class="hub-confirm-bar">
                <input
                  v-if="turn.importPreview.approvalMode === 'REVIEW_REQUIRED'"
                  v-model="importReasons[turn.id]"
                  type="text"
                  class="hub-field-input"
                  placeholder="可填写变更说明（提交教务审核用）"
                >
                <button
                  type="button"
                  class="hub-primary-sm"
                  :disabled="turn.importBusy"
                  @click="confirmScheduleImport(turn, importReasons[turn.id])"
                >
                  {{ turn.importPreview.approvalMode === 'DIRECT' ? '确认直接导入课表' : '确认提交教务审核' }}
                </button>
              </div>

              <div v-if="turn.importOutcome" class="hub-receipt">
                <strong><CheckCircle2 :size="15" /> {{ turn.importOutcome.mode === 'DIRECT' ? '导入完成' : '已提交教务审核' }}</strong>
                <p>{{ turn.importOutcome.message }}</p>
                <p v-if="turn.importOutcome.requestId">审核单号：<code>{{ turn.importOutcome.requestId }}</code></p>
              </div>
            </div>
          </div>

          <!-- 6. 写操作可编辑确认卡（预约 / 报修 / 请假 / 活动报名） -->
          <div v-if="turn.activeCard && turn.cardState !== 'cancelled'" class="hub-action-card">
            <div class="hub-item-head">
              <strong>
                <Wrench v-if="turn.activeCard.actionType === 'REPAIR_CREATE'" :size="14" />
                <FileText v-else :size="14" />
                {{ turn.activeCard.title }}
              </strong>
              <span class="hub-status-pill" v-if="turn.cardState === 'confirmed'">{{ turn.cardResult?.status === 'CONFLICT' ? '占用冲突' : '已提交' }}</span>
            </div>
            <p class="hub-item-sub">{{ turn.activeCard.summary }}</p>

            <!-- 可编辑字段 -->
            <div v-if="turn.cardState !== 'confirmed' && turn.activeCard.fieldSpecs.length && turn.cardFields" class="hub-form-grid">
              <label v-for="spec in turn.activeCard.fieldSpecs" :key="spec.name" class="hub-form-row">
                <span>{{ spec.label }}<em v-if="spec.required">*</em></span>
                <textarea
                  v-if="spec.inputType === 'textarea'"
                  :value="fieldStr(turn, spec.name)"
                  rows="2"
                  class="hub-field-input"
                  @input="setFieldValue(turn, spec.name, ($event.target as HTMLTextAreaElement).value)"
                />
                <select
                  v-else-if="spec.inputType === 'select'"
                  :value="fieldStr(turn, spec.name)"
                  class="hub-field-input"
                  @change="setFieldValue(turn, spec.name, ($event.target as HTMLSelectElement).value)"
                >
                  <option v-for="opt in (spec.options ?? [])" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
                </select>
                <input
                  v-else-if="spec.inputType === 'checkbox'"
                  :checked="fieldBool(turn, spec.name)"
                  type="checkbox"
                  @change="setFieldValue(turn, spec.name, ($event.target as HTMLInputElement).checked)"
                >
                <input
                  v-else-if="spec.inputType === 'number'"
                  :value="fieldStr(turn, spec.name)"
                  type="number"
                  class="hub-field-input"
                  @input="setFieldValue(turn, spec.name, Number(($event.target as HTMLInputElement).value))"
                >
                <input
                  v-else-if="spec.inputType === 'datetime'"
                  :value="fieldStr(turn, spec.name)"
                  type="datetime-local"
                  class="hub-field-input"
                  @input="setFieldValue(turn, spec.name, ($event.target as HTMLInputElement).value)"
                >
                <input
                  v-else
                  :value="fieldStr(turn, spec.name)"
                  :type="spec.inputType"
                  class="hub-field-input"
                  @input="setFieldValue(turn, spec.name, ($event.target as HTMLInputElement).value)"
                >
              </label>
            </div>

            <p v-if="turn.cardError" class="hub-err" role="alert">{{ turn.cardError }}</p>

            <div v-if="turn.cardState !== 'confirmed'" class="hub-item-actions">
              <button
                type="button"
                class="hub-primary-sm"
                :disabled="turn.cardState === 'submitting'"
                @click="confirmTurnCard(turn)"
              >
                {{ turn.cardState === 'submitting' ? '提交中…' : turn.activeCard.submitLabel }}
              </button>
              <button
                type="button"
                class="hub-ghost-btn"
                :disabled="turn.cardState === 'submitting'"
                @click="cancelTurnCard(turn)"
              >
                取消
              </button>
            </div>

            <!-- 提交回执 / 并发冲突备选 -->
            <div v-if="turn.cardResult" class="hub-receipt" :class="{ 'receipt-conflict': turn.cardResult.status === 'CONFLICT' }">
              <strong>
                <AlertTriangle v-if="turn.cardResult.status === 'CONFLICT'" :size="15" />
                <CheckCircle2 v-else :size="15" />
                {{ turn.cardResult.title }} · {{ turn.cardResult.statusLabel }}
              </strong>
              <p>{{ turn.cardResult.message }}</p>
              <p v-if="turn.cardResult.bizId">业务编号：<code>{{ turn.cardResult.bizId }}</code></p>
              <div v-if="turn.cardResult.conflictAlternatives?.length" class="hub-item-actions">
                <button
                  v-for="alt in turn.cardResult.conflictAlternatives"
                  :key="alt.id"
                  type="button"
                  class="hub-primary-sm"
                  @click="selectCandidate(turn, 'ROOM_BOOKING', alt.id, turn.cardFields)"
                >
                  改订 {{ alt.name }}（{{ alt.capacity }}座）
                </button>
              </div>
              <button v-if="turn.cardResult.route" type="button" class="hub-link-btn" @click="goRoute(turn.cardResult.route)">
                前往对应业务页查看 →
              </button>
            </div>
          </div>
          <p v-else-if="turn.cardState === 'cancelled'" class="hub-item-sub">已取消本次操作草稿。</p>

          <!-- 7. 制度依据与反馈 -->
          <details v-if="turn.result.policyCitations?.length" class="hub-citations">
            <summary>参考制度依据（{{ turn.result.policyCitations.length }} 条）</summary>
            <div v-for="c in turn.result.policyCitations" :key="c.versionId + c.anchor" class="hub-citation-item">
              <p><b>{{ c.title }}</b> · {{ c.anchor }}</p>
              <p>{{ c.text }}</p>
              <button
                v-if="realModuleEnabled('portal')"
                type="button"
                class="hub-link-btn"
                @click="goRoute(`/p/M08?id=${encodeURIComponent(c.versionId)}&anchor=${encodeURIComponent(c.anchor)}`)"
              >
                查看生效原文 →
              </button>
            </div>
          </details>

          <div v-if="turn.result.qaId" class="hub-feedback-row">
            <small v-if="feedbackSent.includes(turn.result.qaId)">已记录反馈</small>
            <template v-else>
              <button type="button" class="hub-mini-btn" :disabled="!!feedbackBusy" @click="reportFeedback(turn.result.qaId, 'HELPFUL')">有帮助</button>
              <button type="button" class="hub-mini-btn" :disabled="!!feedbackBusy" @click="reportFeedback(turn.result.qaId, 'UNHELPFUL')">无帮助</button>
            </template>
          </div>
        </div>
      </article>

      <p v-if="feedbackError" class="hub-err" role="alert">{{ feedbackError }}</p>
      <p v-if="error" class="hub-err" role="alert">{{ error }}</p>
    </div>

    <form class="hub-compose" @submit.prevent="submitQuestion()">
      <input
        v-model="question"
        maxlength="2000"
        placeholder="说一句话办事：找空教室、查明天课表、上传课表、报修、请假或问进度…"
      >
      <button type="submit" class="hub-send-btn" :disabled="busy || !question.trim()">
        {{ busy ? '处理中…' : '发送' }}
      </button>
    </form>
  </div>
</template>

<style scoped>
.hub-root { display: flex; flex-direction: column; gap: 12px; height: 100%; min-height: 480px; }
.hub-embedded { min-height: 0; height: 100%; }
.hub-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.hub-badge { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 600; color: #1d4e89; background: #e8f1fc; padding: 4px 10px; border-radius: 999px; }
.hub-stream { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 14px; padding-right: 4px; }
.hub-welcome { background: #f4f8ff; border: 1px solid #d5e4f7; border-radius: 12px; padding: 14px; }
.hub-welcome-title { margin: 0 0 10px; font-size: 13px; color: #24405f; line-height: 1.5; }
.hub-chips { display: flex; flex-wrap: wrap; gap: 8px; }
.hub-chip { background: #fff; color: #163b66; border: 1px solid #bdd3ee; border-radius: 999px; padding: 6px 12px; font-size: 12px; cursor: pointer; text-align: left; }
.hub-chip:hover { background: #eaf3ff; border-color: #4f86c6; }
.hub-turn { display: flex; flex-direction: column; gap: 8px; }
.hub-user-bubble { align-self: flex-end; max-width: 85%; background: #143d6b; color: #fff; padding: 9px 13px; border-radius: 14px 14px 4px 14px; font-size: 13.5px; line-height: 1.5; }
.hub-bot-bubble { align-self: flex-start; width: 100%; background: #fff; border: 1px solid #d7e2f0; border-radius: 12px; padding: 12px 14px; display: flex; flex-direction: column; gap: 9px; box-shadow: 0 2px 8px rgba(15, 39, 68, 0.04); }
.hub-bot-meta { display: flex; align-items: center; gap: 8px; font-size: 12px; color: #3d5a7a; }
.hub-intent-tag { background: #edf4ff; color: #1c5799; padding: 2px 8px; border-radius: 999px; font-size: 11px; }
.hub-warn-tag { background: #fff5e5; color: #a15c00; padding: 2px 8px; border-radius: 999px; font-size: 11px; }
.hub-answer { margin: 0; font-size: 13.5px; line-height: 1.6; color: #16293f; white-space: pre-line; }
.hub-warning { margin: 0; font-size: 12px; color: #8a5600; background: #fff9ec; padding: 6px 9px; border-radius: 8px; }
.hub-card-list { display: flex; flex-direction: column; gap: 8px; }
.hub-item-card, .hub-action-card, .hub-upload-box, .hub-preview-card { border: 1px solid #d6e2f0; border-radius: 10px; padding: 10px 12px; background: #f9fbff; display: flex; flex-direction: column; gap: 6px; }
.hub-action-card { border-color: #88b0df; background: #f2f7ff; }
.hub-item-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: 13px; color: #102a49; }
.hub-item-head strong { display: inline-flex; align-items: center; gap: 5px; }
.hub-cap, .hub-status-pill { font-size: 11px; background: #e3effd; color: #154e8d; padding: 2px 8px; border-radius: 999px; white-space: nowrap; }
.pill-warn { background: #fff1d6; color: #9c5700; }
.hub-done-tag { font-size: 12px; color: #1e7a48; font-weight: 600; }
.hub-item-sub { margin: 0; font-size: 12px; color: #4b637e; line-height: 1.45; }
.hub-slots-row { display: flex; flex-wrap: wrap; gap: 5px; }
.hub-slot-pill { font-size: 11px; background: #e8f7ee; color: #1c6b3d; padding: 2px 7px; border-radius: 6px; }
.hub-item-actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin-top: 2px; }
.hub-form-grid { display: flex; flex-direction: column; gap: 8px; margin-top: 4px; }
.hub-form-row { display: flex; flex-direction: column; gap: 3px; font-size: 12px; color: #2a4563; }
.hub-form-row em { color: #c43d3d; font-style: normal; margin-left: 2px; }
.hub-field-input { width: 100%; border: 1px solid #bfd2e8; border-radius: 7px; padding: 6px 9px; font-size: 13px; background: #fff; color: #132944; box-sizing: border-box; }
.hub-primary-sm { background: #144985; color: #fff; border: 0; border-radius: 7px; padding: 6px 12px; font-size: 12px; font-weight: 600; cursor: pointer; display: inline-flex; align-items: center; gap: 5px; }
.hub-primary-sm:disabled { opacity: 0.55; cursor: not-allowed; }
.hub-ghost-btn { background: #fff; color: #2b486b; border: 1px solid #c9d9ec; border-radius: 7px; padding: 5px 10px; font-size: 12px; cursor: pointer; display: inline-flex; align-items: center; gap: 4px; }
.hub-link-btn { background: transparent; border: 0; padding: 0; color: #1857a0; font-size: 12px; font-weight: 600; cursor: pointer; }
.hub-link-btn:hover { text-decoration: underline; }
.hub-mini-btn { background: transparent; border: 1px solid #d7e2ef; border-radius: 6px; padding: 2px 8px; font-size: 11px; color: #4d6580; cursor: pointer; }
.hub-feedback-row { display: flex; gap: 6px; align-items: center; font-size: 11px; color: #677f98; }
.hub-receipt { background: #edf9f1; border: 1px solid #9fd8b5; border-radius: 8px; padding: 9px 11px; font-size: 12.5px; color: #154e2e; display: flex; flex-direction: column; gap: 4px; }
.hub-receipt strong { display: inline-flex; align-items: center; gap: 5px; }
.hub-receipt p { margin: 0; }
.receipt-conflict { background: #fff6ea; border-color: #ebb774; color: #7a4500; }
.hub-conflict-box { background: #fff2f2; border: 1px solid #f0b4b4; border-radius: 8px; padding: 8px 10px; font-size: 12px; color: #9c1f1f; }
.hub-conflict-box ul { margin: 5px 0 0; padding-left: 16px; }
.hub-scope-list { display: flex; flex-direction: column; gap: 4px; font-size: 12px; }
.hub-scope-row { display: flex; justify-content: space-between; background: #fff; border: 1px solid #e1eaf5; border-radius: 6px; padding: 4px 8px; color: #233f5e; }
.hub-confirm-bar { display: flex; flex-direction: column; gap: 6px; margin-top: 4px; }
.hub-citations { font-size: 12px; color: #3a5674; border-top: 1px dashed #d7e2f0; padding-top: 6px; }
.hub-citation-item { margin-top: 6px; padding: 6px 8px; background: #f7faff; border-radius: 6px; }
.hub-citation-item p { margin: 2px 0; }
.hub-err { margin: 0; color: #b82929; font-size: 12px; background: #fff1f1; padding: 6px 9px; border-radius: 7px; }
.hub-compose { display: flex; gap: 8px; padding-top: 8px; border-top: 1px solid #d9e4f2; }
.hub-compose input { flex: 1; border: 1px solid #b9cee6; border-radius: 9px; padding: 9px 12px; font-size: 13.5px; background: #fff; color: #102742; }
.hub-send-btn { background: #10396a; color: #fff; border: 0; border-radius: 9px; padding: 0 16px; font-size: 13px; font-weight: 600; cursor: pointer; }
.hub-send-btn:disabled { opacity: 0.5; cursor: not-allowed; }
</style>
