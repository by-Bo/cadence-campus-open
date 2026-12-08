<script setup lang="ts">
import { ref } from 'vue'
import { leaveApi, LEAVE_STATUS_LABEL, type LeaveSummary } from '../leaveApi'
import { fmtDateTime, statusTone, useLoader, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const status = ref('')
const page = ref(1)
const size = 10

const state = useLoader(async () => leaveApi.myPage({ status: status.value || undefined, page: page.value, size }))
const items = () => state.data.value?.items ?? []
const total = () => state.data.value?.total ?? 0

const changeStatus = (value: string) => { status.value = value; page.value = 1; void state.reload() }
const go = (delta: number) => { page.value = Math.max(1, page.value + delta); void state.reload() }
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 请假</p>
      <h1>我的请假</h1>
      <p>按状态筛选查看历史申请，进入详情可撤回待审批申请或发起销假。</p>
    </div>
    <button class="primary" type="button" @click="nav.go('M14')">发起请假</button>
  </header>

  <section class="sc-card">
    <header>
      <h2>申请记录</h2>
      <div class="sc-pill-tabs" role="group" aria-label="状态筛选">
        <button v-for="option in [{ value: '', label: '全部' }, { value: 'PENDING', label: '待审批' }, { value: 'APPROVED', label: '已通过' }, { value: 'CLOSE_PENDING', label: '待销假' }, { value: 'CLOSED', label: '已销假' }]"
                :key="option.value" type="button" :aria-pressed="status === option.value" @click="changeStatus(option.value)">{{ option.label }}</button>
      </div>
    </header>

    <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
    <div class="sc-loading" v-else-if="state.loading.value">正在读取请假记录…</div>
    <div class="sc-empty" v-else-if="!items().length">暂无符合条件的请假申请。</div>
    <table class="sc-table" v-else>
      <thead><tr><th>事由</th><th>请假时段</th><th>状态</th><th>附件</th><th></th></tr></thead>
      <tbody>
        <tr v-for="row in items()" :key="row.id">
          <td>
            <a href="#" @click.prevent="nav.go('M16', { id: row.id })">{{ row.reason }}</a>
            <div class="sc-note">{{ fmtDateTime(row.startsAt) }} 起</div>
          </td>
          <td>{{ fmtDateTime(row.startsAt) }}<br><span class="sc-note">至 {{ fmtDateTime(row.endsAt) }}</span></td>
          <td>
            <span class="sc-chip" :class="statusTone(row.status)">{{ LEAVE_STATUS_LABEL[row.status] ?? row.statusLabel }}</span>
            <div class="sc-note" v-if="row.overdue">已超时未销假</div>
          </td>
          <td>{{ row.attachmentCount || '—' }}</td>
          <td><button class="text-btn" type="button" @click="nav.go('M16', { id: row.id })">详情</button></td>
        </tr>
      </tbody>
    </table>
    <div class="sc-pager" v-if="total()">
      <span>共 {{ total() }} 条 · 第 {{ page }} / {{ Math.max(1, Math.ceil(total() / size)) }} 页</span>
      <div class="sc-actions">
        <button class="secondary" type="button" :disabled="page <= 1" @click="go(-1)">上一页</button>
        <button class="secondary" type="button" :disabled="page * size >= total()" @click="go(1)">下一页</button>
      </div>
    </div>
  </section>
</template>
