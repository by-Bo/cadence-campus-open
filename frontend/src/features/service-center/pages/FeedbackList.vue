<script setup lang="ts">
import { computed, ref } from 'vue'
import { feedbackApi, FEEDBACK_STATUS_LABEL, type FeedbackView } from '../feedbackApi'
import { errorText, fmtDateTime, statusTone, useLoader, useQueryId, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const selectedId = useQueryId()
const status = ref('')
const page = ref(1)
const size = 10
const detail = ref<FeedbackView | null>(null)
const detailError = ref('')
const busy = ref('')
const note = ref('')
const score = ref(5)
const comment = ref('')

const state = useLoader(async () => {
  const list = await feedbackApi.myPage({ status: status.value || undefined, page: page.value, size })
  if (selectedId.value) await open(selectedId.value)
  return list
})
const items = computed(() => state.data.value?.items ?? [])
const total = computed(() => state.data.value?.total ?? 0)

async function open(id: string) {
  detailError.value = ''
  try {
    detail.value = await feedbackApi.myDetail(id)
  } catch (e) {
    detail.value = null
    detailError.value = errorText(e)
  }
}

const close = () => { detail.value = null; nav.here({}) }

const run = async (kind: 'note' | 'rate' | 'close') => {
  const current = detail.value
  if (!current) return
  busy.value = kind
  detailError.value = ''
  try {
    if (kind === 'note') detail.value = await feedbackApi.note(current.id, note.value.trim())
    if (kind === 'rate') detail.value = await feedbackApi.rate(current.id, score.value, comment.value.trim() || undefined)
    if (kind === 'close') detail.value = await feedbackApi.close(current.id)
    note.value = ''
  } catch (e) {
    detailError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}

const changeStatus = (value: string) => { status.value = value; page.value = 1; void state.reload() }
const go = (delta: number) => { page.value = Math.max(1, page.value + delta); void state.reload() }
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 意见反馈</p>
      <h1>我的反馈</h1>
      <p>跟踪反馈处理进度，可追加说明、对回复评分，处理完成后关闭反馈。</p>
    </div>
    <button class="primary" type="button" @click="nav.go('M33')">提交反馈</button>
  </header>

  <section class="sc-card" v-if="detail">
    <header>
      <h2>{{ detail.categoryLabel }} · {{ detail.id.slice(0, 8) }}</h2>
      <div class="sc-actions">
        <span class="sc-chip" :class="statusTone(detail.status)">{{ FEEDBACK_STATUS_LABEL[detail.status] ?? detail.statusLabel }}</span>
        <button class="text-btn" type="button" @click="close">关闭详情</button>
      </div>
    </header>
    <div class="sc-kv">
      <div><span>提交人</span><b>{{ detail.submitterName || detail.submitterId }}</b></div>
      <div><span>处理部门</span><b>{{ detail.departmentRole || '—' }}</b></div>
      <div><span>处理人</span><b>{{ detail.assigneeName || '待分派' }}</b></div>
      <div><span>提交时间</span><b>{{ fmtDateTime(detail.createdAt) }}</b></div>
      <div><span>评分</span><b>{{ detail.rating ? detail.rating + ' 分' : '未评价' }}</b></div>
      <div><span>关闭时间</span><b>{{ fmtDateTime(detail.closedAt) }}</b></div>
    </div>
    <div class="sc-banner" style="margin-top:14px">{{ detail.description }}</div>
    <div class="sc-error" v-if="detailError" style="margin-top:12px"><span>{{ detailError }}</span></div>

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
        <fieldset class="sc-fieldset" v-if="detail.allowedActions.includes('NOTE')">
          <legend class="sc-legend">补充说明</legend>
          <textarea v-model="note" rows="2" maxlength="200" placeholder="补充现场情况或联系方式"></textarea>
          <button class="secondary" type="button" :disabled="busy !== '' || !note.trim()" @click="run('note')">{{ busy === 'note' ? '提交中…' : '追加说明' }}</button>
        </fieldset>
        <fieldset class="sc-fieldset" v-if="detail.allowedActions.includes('RATE')">
          <legend class="sc-legend">评价处理结果</legend>
          <div class="sc-form-row">
            <label class="sc-field"><span>评分（1–5）</span><input v-model.number="score" type="number" min="1" max="5" step="1"></label>
            <label class="sc-field"><span>评价说明（选填）</span><input v-model="comment" maxlength="120" placeholder="处理是否及时、结果是否满意"></label>
          </div>
          <button class="primary" type="button" :disabled="busy !== ''" @click="run('rate')">{{ busy === 'rate' ? '提交中…' : '提交评价' }}</button>
        </fieldset>
        <button class="secondary" type="button" v-if="detail.allowedActions.includes('CLOSE')" :disabled="busy !== ''" @click="run('close')">关闭该反馈</button>
        <p class="sc-note" v-if="!detail.allowedActions.length">当前状态无可执行动作，请等待处理人更新。</p>
      </div>
    </div>
  </section>

  <section class="sc-card">
    <header>
      <h2>反馈记录</h2>
      <div class="sc-pill-tabs" role="group" aria-label="状态筛选">
        <button v-for="option in [{ value: '', label: '全部' }, { value: 'SUBMITTED', label: '待处理' }, { value: 'ASSIGNED', label: '已分派' }, { value: 'REPLIED', label: '已回复' }, { value: 'CLOSED', label: '已关闭' }]"
                :key="option.value" type="button" :aria-pressed="status === option.value" @click="changeStatus(option.value)">{{ option.label }}</button>
      </div>
    </header>
    <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
    <div class="sc-loading" v-else-if="state.loading.value">正在读取反馈记录…</div>
    <div class="sc-empty" v-else-if="!items.length">暂无反馈记录，可从「提交意见反馈」发起。</div>
    <table class="sc-table" v-else>
      <thead><tr><th>分类</th><th>内容</th><th>状态</th><th>评分</th><th>更新时间</th><th></th></tr></thead>
      <tbody>
        <tr v-for="row in items" :key="row.id">
          <td>{{ row.categoryLabel }}</td>
          <td><a href="#" @click.prevent="open(row.id); nav.here({ id: row.id })">{{ row.description.slice(0, 40) }}{{ row.description.length > 40 ? '…' : '' }}</a></td>
          <td><span class="sc-chip" :class="statusTone(row.status)">{{ FEEDBACK_STATUS_LABEL[row.status] ?? row.statusLabel }}</span></td>
          <td>{{ row.rating ? row.rating + ' 分' : '—' }}</td>
          <td>{{ fmtDateTime(row.updatedAt) }}</td>
          <td><button class="text-btn" type="button" @click="open(row.id); nav.here({ id: row.id })">查看</button></td>
        </tr>
      </tbody>
    </table>
    <div class="sc-pager" v-if="total">
      <span>共 {{ total }} 条 · 第 {{ page }} / {{ Math.max(1, Math.ceil(total / size)) }} 页</span>
      <div class="sc-actions">
        <button class="secondary" type="button" :disabled="page <= 1" @click="go(-1)">上一页</button>
        <button class="secondary" type="button" :disabled="page * size >= total" @click="go(1)">下一页</button>
      </div>
    </div>
  </section>
</template>
