<script setup lang="ts">
import { computed, ref } from 'vue'
import { leaveApi, LEAVE_STATUS_LABEL } from '../leaveApi'
import { errorText, fmtDateTime, statusTone, useLoader, useQueryId, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const id = useQueryId()
const state = useLoader(async () => {
  if (!id.value) throw new Error('缺少请假编号，请从列表进入')
  return leaveApi.myDetail(id.value)
})
const leave = computed(() => state.data.value)
const busy = ref('')
const actionError = ref('')
const showReason = ref<'' | 'withdraw' | 'close'>('')
const reason = ref('')

const run = async (kind: 'withdraw' | 'close') => {
  if (!leave.value) return
  busy.value = kind
  actionError.value = ''
  try {
    const result = kind === 'withdraw'
      ? await leaveApi.withdraw(leave.value.id, reason.value.trim() || undefined)
      : await leaveApi.requestClose(leave.value.id, reason.value.trim() || undefined)
    state.data.value = result
    showReason.value = ''
    reason.value = ''
  } catch (e) {
    actionError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 请假</p>
      <h1>请假详情</h1>
      <p>查看审批进度与状态时间线；已通过的请假在返校后需要发起销假。</p>
    </div>
    <button class="secondary" type="button" @click="nav.go('M15')">返回列表</button>
  </header>

  <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
  <div class="sc-loading" v-else-if="state.loading.value">正在读取请假详情…</div>
  <template v-else-if="leave">
    <section class="sc-card">
      <header>
        <h2>{{ leave.reason }}</h2>
        <span class="sc-chip" :class="statusTone(leave.status)">{{ LEAVE_STATUS_LABEL[leave.status] ?? leave.statusLabel }}</span>
      </header>
      <div class="sc-kv">
        <div><span>请假学生</span><b>{{ leave.studentName || leave.studentId }}</b></div>
        <div><span>班级</span><b>{{ leave.className || '—' }}</b></div>
        <div><span>审批人</span><b>{{ leave.approverName || leave.approverId || '待分派' }}</b></div>
        <div><span>时长</span><b>{{ fmtDateTime(leave.startsAt) }} 起</b></div>
        <div><span>结束</span><b>{{ fmtDateTime(leave.endsAt) }}</b></div>
        <div><span>提交时间</span><b>{{ fmtDateTime(leave.createdAt) }}</b></div>
        <div><span>最后更新</span><b>{{ fmtDateTime(leave.updatedAt) }}</b></div>
        <div><span>附件</span><b>{{ leave.attachments.length }} 个</b></div>
      </div>
      <div class="sc-banner" v-if="leave.overdue" style="margin-top:14px">该请假已超过结束时间仍未完成销假，请尽快发起销假，避免考勤异常。</div>
      <div class="sc-error" v-if="actionError" style="margin-top:14px"><span>{{ actionError }}</span><button class="text-btn" type="button" @click="actionError = ''">关闭</button></div>

      <div class="sc-actions" v-if="leave.canWithdraw || leave.canClose" style="margin-top:16px">
        <button v-if="leave.canWithdraw" class="secondary" type="button" :disabled="busy !== ''" @click="showReason = 'withdraw'">撤回申请</button>
        <button v-if="leave.canClose" class="primary" type="button" :disabled="busy !== ''" @click="showReason = 'close'">发起销假</button>
      </div>

      <fieldset class="sc-fieldset" v-if="showReason" style="margin-top:16px">
        <legend class="sc-legend">{{ showReason === 'withdraw' ? '撤回原因（选填）' : '销假说明（选填）' }}</legend>
        <textarea v-model="reason" rows="2" maxlength="120" :placeholder="showReason === 'withdraw' ? '例如：行程取消' : '例如：已于 18:30 返校'"></textarea>
        <div class="sc-actions">
          <button class="primary" type="button" :disabled="busy !== ''" @click="run(showReason as 'withdraw' | 'close')">{{ busy ? '提交中…' : '确认提交' }}</button>
          <button class="secondary" type="button" @click="showReason = ''; reason = ''">取消</button>
        </div>
      </fieldset>
    </section>

    <div class="sc-split">
      <section class="sc-card">
        <header><h2>状态时间线</h2><span class="sc-note">按审批、撤回、销假动作记录</span></header>
        <ol class="sc-timeline">
          <li v-for="step in leave.timeline" :key="step.at + step.actionCode" :class="{ soft: !step.reason }">
            <b>{{ step.actionLabel }}</b>
            <small>{{ fmtDateTime(step.at) }} · {{ step.actorName }}</small>
            <p v-if="step.reason">{{ step.reason }}</p>
          </li>
        </ol>
      </section>
      <section class="sc-card">
        <header><h2>附件</h2></header>
        <div class="sc-empty" v-if="!leave.attachments.length">暂无附件（证明材料可在提交时上传，当前仅记录附件引用）。</div>
        <ul class="sc-timeline" v-else>
          <li v-for="file in leave.attachments" :key="file.id"><b>{{ file.name }}</b><small>{{ file.mimeType || '未知类型' }} · {{ Math.round((file.sizeBytes || 0) / 1024) }} KB</small></li>
        </ul>
      </section>
    </div>
  </template>
  <div class="sc-empty" v-else-if="!state.loading.value">未找到该请假记录，可能已被删除或不在当前数据范围内。</div>
</template>
