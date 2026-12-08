<script setup lang="ts">
import { ref } from 'vue'
import { leaveApi, LEAVE_STATUS_LABEL } from '../leaveApi'
import { fmtDateTime, statusTone, useLoader, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const filters = ref({ status: 'PENDING', keyword: '' })
const page = ref(1)
const size = 10
const state = useLoader(() => leaveApi.adminPage({
  status: filters.value.status || undefined,
  keyword: filters.value.keyword.trim() || undefined,
  page: page.value,
  size,
}))
const search = () => { page.value = 1; void state.reload() }
const changeStatus = (value: string) => { filters.value.status = value; search() }
const go = (delta: number) => { page.value = Math.max(1, page.value + delta); void state.reload() }
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>辅导员 · 请假审批</p>
      <h1>请假审批列表</h1>
      <p>按状态与学生/事由关键词筛选待办，进入详情完成通过、驳回或销假确认。</p>
    </div>
  </header>

  <section class="sc-card">
    <header>
      <h2>待办与历史</h2>
      <div class="sc-pill-tabs" role="group" aria-label="状态筛选">
        <button v-for="option in [{ value: 'PENDING', label: '待审批' }, { value: 'CLOSE_PENDING', label: '待销假' }, { value: 'APPROVED', label: '已通过' }, { value: 'REJECTED', label: '已驳回' }, { value: '', label: '全部' }]"
                :key="option.value" type="button" :aria-pressed="filters.status === option.value" @click="changeStatus(option.value)">{{ option.label }}</button>
      </div>
    </header>
    <form class="sc-form-row" @submit.prevent="search">
      <label class="sc-field"><span>关键词</span><input v-model="filters.keyword" placeholder="学生姓名、学号或请假事由"></label>
      <div class="sc-field"><span>&nbsp;</span><button class="secondary" type="submit">查询</button></div>
    </form>

    <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
    <div class="sc-loading" v-else-if="state.loading.value">正在读取审批列表…</div>
    <div class="sc-empty" v-else-if="!(state.data.value?.items ?? []).length">当前筛选下没有请假申请。</div>
    <table class="sc-table" v-else>
      <thead><tr><th>学生</th><th>事由</th><th>请假时段</th><th>状态</th><th></th></tr></thead>
      <tbody>
        <tr v-for="row in state.data.value?.items ?? []" :key="row.id">
          <td><b>{{ row.studentName || row.studentId }}</b><div class="sc-note">{{ row.className || row.studentId }}</div></td>
          <td><a href="#" @click.prevent="nav.go('A19', { id: row.id })">{{ row.reason }}</a></td>
          <td>{{ fmtDateTime(row.startsAt) }}<div class="sc-note">至 {{ fmtDateTime(row.endsAt) }}</div></td>
          <td>
            <span class="sc-chip" :class="statusTone(row.status)">{{ LEAVE_STATUS_LABEL[row.status] ?? row.statusLabel }}</span>
            <div class="sc-note" v-if="row.overdue">已超时未销假</div>
          </td>
          <td><button class="text-btn" type="button" @click="nav.go('A19', { id: row.id })">审批</button></td>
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
</template>
