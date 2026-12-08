<script setup lang="ts">
import { computed, ref } from 'vue'
import { feedbackApi, FEEDBACK_CATEGORIES, FEEDBACK_STATUS_LABEL, type FeedbackView } from '../feedbackApi'
import { errorText, fmtDateTime, statusTone, useLoader, useQueryId, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const selectedId = useQueryId()
const filters = ref({ status: 'SUBMITTED', keyword: '' })
const page = ref(1)
const size = 10
const detail = ref<FeedbackView | null>(null)
const detailError = ref('')
const busy = ref('')
const assignee = ref('')
const assignNote = ref('')
const reply = ref('')
const note = ref('')

const state = useLoader(async () => {
  const list = await feedbackApi.adminPage({
    status: filters.value.status || undefined,
    keyword: filters.value.keyword.trim() || undefined,
    page: page.value,
    size,
  })
  if (selectedId.value) await open(selectedId.value)
  return list
})
const rows = computed(() => state.data.value?.items ?? [])

async function open(id: string) {
  detailError.value = ''
  try {
    detail.value = await feedbackApi.adminDetail(id)
    assignee.value = detail.value.assigneeId ?? ''
  } catch (e) {
    detail.value = null
    detailError.value = errorText(e)
  }
}

const departmentOf = (code: string) => FEEDBACK_CATEGORIES.find(item => item.code === code)?.department ?? '管理员'
const search = () => { page.value = 1; void state.reload() }
const changeStatus = (value: string) => { filters.value.status = value; search() }
const go = (delta: number) => { page.value = Math.max(1, page.value + delta); void state.reload() }

const run = async (kind: 'assign' | 'reply' | 'note' | 'close') => {
  const current = detail.value
  if (!current) return
  busy.value = kind
  detailError.value = ''
  try {
    if (kind === 'assign') detail.value = await feedbackApi.assign(current.id, { assigneeId: assignee.value.trim() || null, note: assignNote.value.trim() || null })
    if (kind === 'reply') detail.value = await feedbackApi.reply(current.id, reply.value.trim())
    if (kind === 'note') detail.value = await feedbackApi.adminNote(current.id, note.value.trim())
    if (kind === 'close') detail.value = await feedbackApi.close(current.id)
    assignNote.value = ''
    reply.value = ''
    note.value = ''
  } catch (e) {
    detailError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}
</script>

<template>
  <section class="sc">
    <section class="sc-card" v-if="detail">
      <header>
        <h2>{{ detail.categoryLabel }} · {{ detail.submitterName || detail.submitterId }}</h2>
        <div class="sc-actions">
          <span class="sc-chip" :class="statusTone(detail.status)">{{ FEEDBACK_STATUS_LABEL[detail.status] ?? detail.statusLabel }}</span>
          <button class="text-btn" type="button" @click="detail = null; nav.here({})">关闭详情</button>
        </div>
      </header>
      <div class="sc-kv">
        <div><span>提交人</span><b>{{ detail.submitterName || detail.submitterId }}</b></div>
        <div><span>受理部门</span><b>{{ detail.departmentRole || departmentOf(detail.categoryCode) }}</b></div>
        <div><span>处理人</span><b>{{ detail.assigneeName || '待分派' }}</b></div>
        <div><span>提交时间</span><b>{{ fmtDateTime(detail.createdAt) }}</b></div>
        <div><span>是否逾期</span><b>{{ detail.overdue ? '已逾期' : '未逾期' }}</b></div>
        <div><span>学生评分</span><b>{{ detail.rating ? detail.rating + ' 分' : '未评价' }}</b></div>
      </div>
      <div class="sc-banner" style="margin-top:14px">{{ detail.description }}</div>
      <div class="sc-error" v-if="detailError" style="margin-top:12px"><span>{{ detailError }}</span><button class="text-btn" type="button" @click="detailError = ''">关闭</button></div>

      <div class="sc-split" style="margin-top:16px">
        <div>
          <h3>处理时间线</h3>
          <ol class="sc-timeline" style="margin-top:12px">
            <li v-for="step in detail.timeline" :key="step.at + step.actionCode" :class="{ soft: !step.note }">
              <b>{{ step.actionLabel }}</b>
              <small>{{ fmtDateTime(step.at) }} · {{ step.actorName }}</small>
              <p v-if="step.note">{{ step.note }}</p>
            </li>
          </ol>
        </div>
        <div class="sc-form">
          <fieldset class="sc-fieldset" v-if="detail.allowedActions.includes('ASSIGN')">
            <legend class="sc-legend">分派处理</legend>
            <label class="sc-field"><span>处理人账号（留空自动分配部门首个可用账号）</span><input v-model="assignee" placeholder="如 logistics-01"></label>
            <label class="sc-field"><span>分派备注</span><input v-model="assignNote" maxlength="100" placeholder="说明处理要求"></label>
            <button class="secondary" type="button" :disabled="busy !== ''" @click="run('assign')">{{ busy === 'assign' ? '分派中…' : '确认分派' }}</button>
          </fieldset>
          <fieldset class="sc-fieldset" v-if="detail.allowedActions.includes('REPLY')">
            <legend class="sc-legend">正式回复</legend>
            <textarea v-model="reply" rows="3" maxlength="300" placeholder="回复将展示给学生，并触发评价"></textarea>
            <button class="primary" type="button" :disabled="busy !== '' || !reply.trim()" @click="run('reply')">{{ busy === 'reply' ? '提交中…' : '提交回复' }}</button>
          </fieldset>
          <fieldset class="sc-fieldset" v-if="detail.allowedActions.includes('NOTE')">
            <legend class="sc-legend">内部备注</legend>
            <input v-model="note" maxlength="120" placeholder="仅处理端可见">
            <button class="secondary" type="button" :disabled="busy !== '' || !note.trim()" @click="run('note')">{{ busy === 'note' ? '提交中…' : '添加备注' }}</button>
          </fieldset>
          <button class="secondary" type="button" v-if="detail.allowedActions.includes('CLOSE')" :disabled="busy !== ''" @click="run('close')">关闭反馈</button>
          <p class="sc-note" v-if="!detail.allowedActions.length">当前状态无可执行动作。</p>
        </div>
      </div>
    </section>

    <section class="sc-card">
      <header>
        <h2>反馈处理</h2>
        <div class="sc-pill-tabs" role="group" aria-label="状态筛选">
          <button v-for="option in [{ value: 'SUBMITTED', label: '待分派' }, { value: 'ASSIGNED', label: '已分派' }, { value: 'REPLIED', label: '已回复' }, { value: 'CLOSED', label: '已关闭' }, { value: '', label: '全部' }]"
                  :key="option.value" type="button" :aria-pressed="filters.status === option.value" @click="changeStatus(option.value)">{{ option.label }}</button>
        </div>
      </header>
      <form class="sc-actions" @submit.prevent="search" style="margin-bottom:12px">
        <input v-model="filters.keyword" placeholder="关键词：内容或学生" style="min-width:220px">
        <button class="secondary" type="submit">查询</button>
      </form>
      <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
      <div class="sc-loading" v-else-if="state.loading.value">正在读取反馈列表…</div>
      <div class="sc-empty" v-else-if="!rows.length">当前筛选下没有反馈。</div>
      <table class="sc-table" v-else>
        <thead><tr><th>分类</th><th>学生</th><th>内容</th><th>状态</th><th>处理人</th><th></th></tr></thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.categoryLabel }}<div class="sc-note">{{ departmentOf(row.categoryCode) }}</div></td>
            <td>{{ row.submitterName || row.submitterId }}</td>
            <td><a href="#" @click.prevent="open(row.id); nav.here({ id: row.id })">{{ row.description.slice(0, 36) }}{{ row.description.length > 36 ? '…' : '' }}</a></td>
            <td><span class="sc-chip" :class="statusTone(row.status)">{{ FEEDBACK_STATUS_LABEL[row.status] ?? row.statusLabel }}</span></td>
            <td>{{ row.assigneeName || '—' }}</td>
            <td><button class="text-btn" type="button" @click="open(row.id); nav.here({ id: row.id })">处理</button></td>
          </tr>
        </tbody>
      </table>
      <div class="sc-pager" v-if="state.data.value?.total">
        <span>共 {{ state.data.value.total }} 条 · 第 {{ page }} / {{ Math.max(1, Math.ceil(state.data.value.total / size)) }} 页</span>
        <div class="sc-actions">
          <button class="secondary" type="button" :disabled="page <= 1" @click="go(-1)">上一页</button>
          <button class="secondary" type="button" :disabled="page * size >= state.data.value.total" @click="go(1)">下一页</button>
        </div>
      </div>
    </section>
  </section>
</template>
