<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { scheduleImportApi, type ScheduleChangeRequest } from '../../services/apiContracts'

const emit = defineEmits<{ saved: [] }>()
const requests = ref<ScheduleChangeRequest[]>([])
const page = ref(1)
const total = ref(0)
const status = ref('PENDING_REVIEW')
const busy = ref(false)
const error = ref('')
const notice = ref('')
const decision = ref<{ row: ScheduleChangeRequest; action: 'approve' | 'reject' }>()
const comment = ref('')

async function load(targetPage = 1) {
  busy.value = true
  error.value = ''
  try {
    const response = await scheduleImportApi.adminRequests({ page: targetPage, size: 10 }, status.value || undefined)
    requests.value = response.items
    total.value = response.total
    page.value = targetPage
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '读取课表审核单失败。'
  } finally { busy.value = false }
}

function review(row: ScheduleChangeRequest, action: 'approve' | 'reject') {
  comment.value = ''
  decision.value = { row, action }
}

async function submit() {
  if (!decision.value || busy.value) return
  const { row, action } = decision.value
  busy.value = true
  error.value = ''
  notice.value = ''
  try {
    const result = await scheduleImportApi[action](row.id, comment.value.trim())
    notice.value = `审核单 ${result.id} · ${result.statusLabel}`
    decision.value = undefined
    emit('saved')
    await load()
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '审核未提交，请检查后重试。'
  } finally { busy.value = false }
}

onMounted(() => load())
</script>

<template>
  <section class="schedule-review" aria-labelledby="schedule-review-title">
    <div class="review-heading">
      <h2 id="schedule-review-title">教师课表审核</h2>
      <label>审核状态 <select v-model="status" :disabled="busy" @change="load()">
        <option value="PENDING_REVIEW">待审核</option>
        <option value="APPROVED">已通过</option>
        <option value="REJECTED">已拒绝</option>
        <option value="">全部</option>
      </select></label>
    </div>
    <p v-if="error" role="alert">{{ error }}</p>
    <p v-if="notice" role="status">{{ notice }}</p>
    <p v-if="busy" role="status">正在处理…</p>
    <p v-else-if="!requests.length && !error">暂无审核单。</p>
    <article v-for="row in requests" :key="row.id" class="review-item">
      <strong>{{ row.applicantName || row.applicantId }} · {{ row.semesterName || row.semesterId }} · {{ row.statusLabel }}</strong>
      <p>{{ row.reason }}</p>
      <p class="review-summary">{{ row.summary }}</p>
      <p v-if="row.reviewComment">审核意见：{{ row.reviewComment }}</p>
      <div v-if="row.status === 'PENDING_REVIEW' && decision?.row.id !== row.id" class="review-actions">
        <button class="primary" type="button" :disabled="busy" @click="review(row, 'approve')">审核通过</button>
        <button class="secondary" type="button" :disabled="busy" @click="review(row, 'reject')">拒绝</button>
      </div>
      <form v-if="decision?.row.id === row.id" @submit.prevent="submit">
        <label>审核意见 <input v-model="comment" maxlength="500" :required="decision.action === 'reject'"></label>
        <div class="review-actions">
          <button class="primary" type="submit" :disabled="busy">{{ decision.action === 'approve' ? '确认通过并更新课表' : '确认拒绝' }}</button>
          <button class="secondary" type="button" :disabled="busy" @click="decision = undefined">取消</button>
        </div>
      </form>
    </article>
    <div v-if="total > 10" class="review-actions">
      <button class="secondary" type="button" :disabled="busy || page === 1" @click="load(page - 1)">上一页</button>
      <span>第 {{ page }} 页 · 共 {{ total }} 条</span>
      <button class="secondary" type="button" :disabled="busy || page * 10 >= total" @click="load(page + 1)">下一页</button>
    </div>
  </section>
</template>

<style scoped>
.schedule-review { margin: 18px 0; padding: 16px; border: 1px solid #d6e1ee; border-radius: 10px; }
.review-heading, .review-actions { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.review-heading { justify-content: space-between; }
.review-heading h2 { margin: 0; font-size: 18px; }
.review-item { padding: 12px 0; border-top: 1px solid #d6e1ee; margin-top: 12px; }
.review-summary { white-space: pre-line; overflow-wrap: anywhere; }
.review-item form { display: grid; gap: 8px; }
</style>
