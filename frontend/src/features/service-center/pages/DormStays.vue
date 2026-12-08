<script setup lang="ts">
import { computed, ref } from 'vue'
import { dormApi, STAY_TYPE_LABEL, type StayView } from '../dormApi'
import { errorText, fmtDateTime, useLoader, useRouterLink } from '../lib'
import { useRoute } from 'vue-router'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const route = useRoute()
const filters = ref({ active: true as boolean | undefined, studentId: '' })
const page = ref(1)
const size = 10
const state = useLoader(() => dormApi.stays({
  active: filters.value.active,
  studentId: filters.value.studentId.trim() || undefined,
  page: page.value,
  size,
}))
const rows = computed(() => state.data.value?.items ?? [])

const checkIn = ref({ studentId: '', bedId: String(route.query.bed ?? ''), room: String(route.query.room ?? ''), reason: '' })
const formError = ref('')
const notice = ref('')
const busy = ref('')

const transferOf = ref<StayView | null>(null)
const transfer = ref({ newBedId: '', reason: '' })
const checkoutOf = ref<StayView | null>(null)
const checkoutReason = ref('')

const reload = () => { void state.reload() }
const search = () => { page.value = 1; reload() }
const setActive = (value: boolean | undefined) => { filters.value.active = value; search() }

const doCheckIn = async () => {
  formError.value = ''
  notice.value = ''
  if (!checkIn.value.studentId.trim() || !checkIn.value.bedId.trim()) {
    formError.value = '请填写学生账号与床位编号'
    return
  }
  busy.value = 'checkin'
  try {
    const result = await dormApi.checkIn({
      studentId: checkIn.value.studentId.trim(),
      bedId: checkIn.value.bedId.trim(),
      reason: checkIn.value.reason.trim() || null,
    })
    notice.value = `已为 ${result.studentName || result.studentId} 办理入住：${result.roomCode} · ${result.bedCode} 号床`
    checkIn.value = { studentId: '', bedId: '', room: '', reason: '' }
    reload()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}

const doTransfer = async () => {
  if (!transferOf.value) return
  formError.value = ''
  notice.value = ''
  if (!transfer.value.newBedId.trim()) { formError.value = '请填写新床位编号'; return }
  busy.value = 'transfer'
  try {
    const result = await dormApi.transfer(transferOf.value.id, { newBedId: transfer.value.newBedId.trim(), reason: transfer.value.reason.trim() || null })
    notice.value = `调宿完成：${result.roomCode} · ${result.bedCode} 号床`
    transferOf.value = null
    transfer.value = { newBedId: '', reason: '' }
    reload()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}

const doCheckout = async () => {
  if (!checkoutOf.value) return
  formError.value = ''
  notice.value = ''
  busy.value = 'checkout'
  try {
    const result = await dormApi.checkout(checkoutOf.value.id, checkoutReason.value.trim() || null)
    notice.value = `已退宿：${result.roomCode} · ${result.bedCode} 号床`
    checkoutOf.value = null
    checkoutReason.value = ''
    reload()
  } catch (e) {
    formError.value = errorText(e)
  } finally {
    busy.value = ''
  }
}

const go = (delta: number) => { page.value = Math.max(1, page.value + delta); reload() }
</script>

<template>
  <section class="sc">
    <div class="sc-split">
      <section class="sc-card">
        <header>
          <h2>住宿台账</h2>
          <div class="sc-pill-tabs" role="group" aria-label="在住筛选">
            <button type="button" :aria-pressed="filters.active === true" @click="setActive(true)">在住</button>
            <button type="button" :aria-pressed="filters.active === false" @click="setActive(false)">已结束</button>
            <button type="button" :aria-pressed="filters.active === undefined" @click="setActive(undefined)">全部</button>
          </div>
        </header>
        <form class="sc-actions" @submit.prevent="search" style="margin-bottom:12px">
          <input v-model="filters.studentId" placeholder="按学生账号筛选" style="min-width:200px">
          <button class="secondary" type="submit">查询</button>
        </form>
        <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="reload">重试</button></div>
        <div class="sc-loading" v-else-if="state.loading.value">正在读取住宿记录…</div>
        <div class="sc-empty" v-else-if="!rows.length">当前筛选下没有住宿记录。</div>
        <table class="sc-table" v-else>
          <thead><tr><th>学生</th><th>房间 / 床位</th><th>入住</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td><b>{{ row.studentName || row.studentId }}</b><div class="sc-note">{{ row.studentId }}</div></td>
              <td>{{ row.roomCode }} · {{ row.bedCode }} 号床<div class="sc-note">{{ row.buildingCode }} 栋 {{ row.floorNo ?? '—' }} 层</div></td>
              <td>{{ fmtDateTime(row.startsAt) }}<div class="sc-note" v-if="row.endsAt">退宿 {{ fmtDateTime(row.endsAt) }}</div></td>
              <td>
                <span class="sc-chip" :class="row.active ? 'ok' : 'neutral'">{{ row.active ? '在住' : '已结束' }}</span>
                <div class="sc-note">{{ STAY_TYPE_LABEL[row.stayType || ''] || '—' }}</div>
              </td>
              <td>
                <div class="sc-actions" v-if="row.active">
                  <button class="text-btn" type="button" @click="transferOf = row; transfer = { newBedId: '', reason: '' }; formError = ''">调宿</button>
                  <button class="text-btn" type="button" @click="checkoutOf = row; checkoutReason = ''; formError = ''">退宿</button>
                </div>
                <span class="sc-note" v-else>—</span>
              </td>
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

      <aside class="sc-form">
        <section class="sc-card">
          <header><h2>办理入住</h2><button class="text-btn" type="button" @click="nav.go('A20')">查空床</button></header>
          <div class="sc-banner" v-if="notice" style="margin-bottom:12px">{{ notice }}</div>
          <div class="sc-error" v-if="formError" style="margin-bottom:12px"><span>{{ formError }}</span><button class="text-btn" type="button" @click="formError = ''">关闭</button></div>
          <form class="sc-form" @submit.prevent="doCheckIn">
            <label class="sc-field"><span>学生账号</span><input v-model="checkIn.studentId" placeholder="如 student-02" required></label>
            <label class="sc-field"><span>床位编号</span><input v-model="checkIn.bedId" placeholder="如 dorm-bed-d1-101-3" required><small>{{ checkIn.room ? '来自房间 ' + checkIn.room : '可在宿舍资源床位明细中获取' }}</small></label>
            <label class="sc-field"><span>备注（选填）</span><input v-model="checkIn.reason" maxlength="100" placeholder="如新生入住、复学入住"></label>
            <button class="primary" type="submit" :disabled="busy !== ''">{{ busy === 'checkin' ? '办理中…' : '确认入住' }}</button>
            <p class="sc-note">同一学生仅允许一条在住记录；同一床位仅允许一人，冲突时接口返回 409。</p>
          </form>
        </section>

        <section class="sc-card" v-if="transferOf">
          <header><h2>调宿</h2><button class="text-btn" type="button" @click="transferOf = null">取消</button></header>
          <p class="sc-note" style="margin-bottom:10px">{{ transferOf.studentName || transferOf.studentId }}：{{ transferOf.roomCode }} · {{ transferOf.bedCode }} 号床 → 新床位</p>
          <form class="sc-form" @submit.prevent="doTransfer">
            <label class="sc-field"><span>新床位编号</span><input v-model="transfer.newBedId" placeholder="如 dorm-bed-d1-102-2" required></label>
            <label class="sc-field"><span>调宿原因</span><input v-model="transfer.reason" maxlength="100" placeholder="如调整到同层空床"></label>
            <button class="primary" type="submit" :disabled="busy !== ''">{{ busy === 'transfer' ? '调宿中…' : '确认调宿' }}</button>
            <p class="sc-note">调宿在同一事务内释放旧床并占用新床，失败会整体回滚。</p>
          </form>
        </section>

        <section class="sc-card" v-if="checkoutOf">
          <header><h2>退宿</h2><button class="text-btn" type="button" @click="checkoutOf = null">取消</button></header>
          <p class="sc-note" style="margin-bottom:10px">{{ checkoutOf.studentName || checkoutOf.studentId }}：{{ checkoutOf.roomCode }} · {{ checkoutOf.bedCode }} 号床</p>
          <form class="sc-form" @submit.prevent="doCheckout">
            <label class="sc-field"><span>退宿原因</span><input v-model="checkoutReason" maxlength="100" placeholder="如毕业退宿、休学退宿"></label>
            <button class="primary" type="submit" :disabled="busy !== ''">{{ busy === 'checkout' ? '办理中…' : '确认退宿' }}</button>
          </form>
        </section>
      </aside>
    </div>
  </section>
</template>
