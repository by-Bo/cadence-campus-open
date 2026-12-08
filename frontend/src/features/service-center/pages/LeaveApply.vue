<script setup lang="ts">
import { computed, ref } from 'vue'
import { leaveApi } from '../leaveApi'
import { durationText, errorText, fromInputValue, todayInput, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const form = ref({ startsAt: todayInput(1, 8), endsAt: todayInput(1, 18), reason: '', contactPhone: '' })
const submitting = ref(false)
const error = ref('')
const created = ref<{ id: string; statusLabel: string } | null>(null)

const duration = computed(() => {
  const start = fromInputValue(form.value.startsAt)
  const end = fromInputValue(form.value.endsAt)
  if (!start || !end || end <= start) return ''
  return durationText(start, end)
})

const validate = () => {
  const start = fromInputValue(form.value.startsAt)
  const end = fromInputValue(form.value.endsAt)
  if (!start || !end) return '请完整填写开始与结束时间'
  if (end <= start) return '结束时间必须晚于开始时间'
  if (end - start > 7 * 24 * 3600000) return '单次请假不能超过 7 天，请分段提交'
  if (!form.value.reason.trim()) return '请填写请假事由'
  if (form.value.reason.trim().length < 5) return '请假事由至少 5 个字，方便辅导员判断'
  return ''
}

const submit = async () => {
  error.value = ''
  const problem = validate()
  if (problem) { error.value = problem; return }
  submitting.value = true
  try {
    const result = await leaveApi.create({
      startsAt: fromInputValue(form.value.startsAt)!,
      endsAt: fromInputValue(form.value.endsAt)!,
      reason: form.value.reason.trim(),
      contactPhone: form.value.contactPhone.trim() || null,
    })
    created.value = { id: result.id, statusLabel: result.statusLabel }
  } catch (e) {
    error.value = errorText(e)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 请假</p>
      <h1>提交请假申请</h1>
      <p>填写离校时段与事由，提交后由辅导员审批；审批通过后需在返校时申请销假。</p>
    </div>
    <button class="secondary" type="button" @click="nav.go('M15')">查看我的请假</button>
  </header>

  <div v-if="created" class="sc-card">
    <header><h2>申请已提交</h2><span class="sc-chip warn">{{ created.statusLabel }}</span></header>
    <div class="sc-kv">
      <div><span>申请编号</span><b>{{ created.id.slice(0, 8) }}</b></div>
      <div><span>时长</span><b>{{ duration }}</b></div>
      <div><span>下一步</span><b>等待辅导员审批</b></div>
    </div>
    <div class="sc-actions" style="margin-top:18px">
      <button class="primary" type="button" @click="nav.go('M16', { id: created.id })">查看详情与进度</button>
      <button class="secondary" type="button" @click="nav.go('M15')">返回列表</button>
      <button class="text-btn" type="button" @click="created = null">继续提交</button>
    </div>
  </div>

  <div v-else class="sc-split">
    <form class="sc-card sc-form" @submit.prevent="submit">
      <header><h2>请假信息</h2><span class="sc-note">时间为北京时间，数据库按毫秒存储</span></header>
      <div class="sc-form-row">
        <label class="sc-field"><span>开始时间</span><input v-model="form.startsAt" type="datetime-local" required></label>
        <label class="sc-field"><span>结束时间</span><input v-model="form.endsAt" type="datetime-local" required></label>
      </div>
      <label class="sc-field">
        <span>请假事由</span>
        <textarea v-model="form.reason" rows="4" maxlength="300" placeholder="例如：发热就诊，需请假一天，已与家长沟通"></textarea>
        <small>{{ form.reason.length }}/300，请说明原因与去向，便于审批判断</small>
      </label>
      <div class="sc-form-row">
        <label class="sc-field"><span>紧急联系电话（选填）</span><input v-model="form.contactPhone" type="tel" maxlength="20" placeholder="便于辅导员紧急联系"></label>
        <div class="sc-field"><span>预计时长</span><div class="sc-banner">{{ duration || '填写起止时间后自动计算' }}</div></div>
      </div>
      <div class="sc-error" v-if="error"><span>{{ error }}</span><button class="text-btn" type="button" @click="error = ''">关闭</button></div>
      <div class="sc-actions">
        <button class="primary" type="submit" :disabled="submitting">{{ submitting ? '提交中…' : '提交申请' }}</button>
        <button class="secondary" type="button" @click="form = { startsAt: todayInput(1, 8), endsAt: todayInput(1, 18), reason: '', contactPhone: '' }">重置</button>
      </div>
    </form>

    <aside class="sc-card">
      <header><h2>提交规则</h2></header>
      <ul class="sc-timeline">
        <li><b>时间不可重叠</b><small>同一时段只能有一条待审批或已通过的申请，系统会按状态机校验。</small></li>
        <li><b>48 小时未审批自动过期</b><small>超时未处理的申请会标记为「已过期」，需重新提交。</small></li>
        <li><b>销假两步确认</b><small>返校后先由学生发起销假申请，再由辅导员确认关闭。</small></li>
        <li class="soft"><b>到期提醒</b><small>已通过且超过结束时间的请假会进入催办清单，每日 08:05 生成。</small></li>
      </ul>
    </aside>
  </div>
</template>
