<script setup lang="ts">
import { computed, ref } from 'vue'
import { leaveApi, LEAVE_STATUS_LABEL } from '../leaveApi'
import { errorText, fmtDateTime, statusTone, useLoader, useQueryId, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const id = useQueryId()
const state = useLoader(async () => {
  if (!id.value) throw new Error('缺少请假编号，请从审批列表进入')
  return leaveApi.adminDetail(id.value)
})
const leave = computed(() => state.data.value)
const busy = ref('')
const error = ref('')
const decision = ref<'approve' | 'reject' | 'confirm' | ''>('')
const reason = ref('')

const submit = async () => {
  if (!leave.value || !decision.value) return
  if (decision.value === 'reject' && reason.value.trim().length < 3) {
    error.value = '驳回必须填写原因，至少 3 个字'
    return
  }
  busy.value = decision.value
  error.value = ''
  try {
    const result = decision.value === 'approve'
      ? await leaveApi.approve(leave.value.id, reason.value.trim() || undefined)
      : decision.value === 'reject'
        ? await leaveApi.reject(leave.value.id, reason.value.trim())
        : await leaveApi.confirmClose(leave.value.id, reason.value.trim() || undefined)
    state.data.value = result
    decision.value = ''
    reason.value = ''
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = ''
  }
}
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>辅导员 · 请假审批</p>
      <h1>请假审批详情</h1>
      <p>核对请假时段与事由后给出结论；已通过的请假在结束后可确认销假。</p>
    </div>
    <button class="secondary" type="button" @click="nav.go('A18')">返回列表</button>
  </header>

  <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
  <div class="sc-loading" v-else-if="state.loading.value">正在读取审批详情…</div>
  <template v-else-if="leave">
    <section class="sc-card">
      <header>
        <h2>{{ leave.studentName || leave.studentId }} · {{ leave.reason }}</h2>
        <span class="sc-chip" :class="statusTone(leave.status)">{{ LEAVE_STATUS_LABEL[leave.status] ?? leave.statusLabel }}</span>
      </header>
      <div class="sc-kv">
        <div><span>学生</span><b>{{ leave.studentName || leave.studentId }}</b></div>
        <div><span>班级</span><b>{{ leave.className || '—' }}</b></div>
        <div><span>开始</span><b>{{ fmtDateTime(leave.startsAt) }}</b></div>
        <div><span>结束</span><b>{{ fmtDateTime(leave.endsAt) }}</b></div>
        <div><span>提交时间</span><b>{{ fmtDateTime(leave.createdAt) }}</b></div>
        <div><span>审批人</span><b>{{ leave.approverName || leave.approverId || '—' }}</b></div>
        <div><span>附件</span><b>{{ leave.attachments.length }} 个</b></div>
        <div><span>状态版本</span><b>v{{ leave.version }}</b></div>
      </div>
      <div class="sc-banner" v-if="leave.overdue" style="margin-top:14px">学生已超过请假结束时间，请重点核查是否返校并尽快确认销假。</div>

      <div class="sc-actions" style="margin-top:18px">
        <button class="primary" type="button" v-if="leave.canApprove" :disabled="busy !== ''" @click="decision = 'approve'; reason = ''">通过申请</button>
        <button class="secondary" type="button" v-if="leave.canReject" :disabled="busy !== ''" @click="decision = 'reject'; reason = ''">驳回申请</button>
        <button class="primary" type="button" v-if="leave.canConfirmClose" :disabled="busy !== ''" @click="decision = 'confirm'; reason = ''">确认销假</button>
        <span class="sc-note" v-if="!leave.canApprove && !leave.canReject && !leave.canConfirmClose">当前状态无需处理。</span>
      </div>

      <div class="sc-error" v-if="error" style="margin-top:14px"><span>{{ error }}</span><button class="text-btn" type="button" @click="error = ''">关闭</button></div>

      <fieldset class="sc-fieldset" v-if="decision" style="margin-top:16px">
        <legend class="sc-legend">
          {{ decision === 'approve' ? '审批意见（选填）' : decision === 'reject' ? '驳回原因（必填）' : '销假备注（选填）' }}
        </legend>
        <textarea v-model="reason" rows="2" maxlength="150" :placeholder="decision === 'reject' ? '例如：该时段有必修课考核，请调整时间' : '可填写提醒事项'"></textarea>
        <div class="sc-actions">
          <button class="primary" type="button" :disabled="busy !== ''" @click="submit">
            {{ busy ? '提交中…' : decision === 'approve' ? '确认通过' : decision === 'reject' ? '确认驳回' : '确认销假' }}
          </button>
          <button class="secondary" type="button" @click="decision = ''; reason = ''">取消</button>
        </div>
      </fieldset>
    </section>

    <div class="sc-split">
      <section class="sc-card">
        <header><h2>状态时间线</h2><span class="sc-note">状态机按动作记录，重复提交会被 version 条件更新拦截</span></header>
        <ol class="sc-timeline">
          <li v-for="step in leave.timeline" :key="step.at + step.actionCode" :class="{ soft: !step.reason }">
            <b>{{ step.actionLabel }}</b>
            <small>{{ fmtDateTime(step.at) }} · {{ step.actorName }}</small>
            <p v-if="step.reason">{{ step.reason }}</p>
          </li>
        </ol>
      </section>
      <section class="sc-card">
        <header><h2>证明材料</h2></header>
        <div class="sc-empty" v-if="!leave.attachments.length">未上传附件。</div>
        <ul class="sc-timeline" v-else>
          <li v-for="file in leave.attachments" :key="file.id"><b>{{ file.name }}</b><small>{{ file.mimeType || '未知类型' }} · {{ Math.round((file.sizeBytes || 0) / 1024) }} KB</small></li>
        </ul>
      </section>
    </div>
  </template>
</template>
