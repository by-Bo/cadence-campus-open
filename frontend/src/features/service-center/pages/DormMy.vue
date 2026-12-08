<script setup lang="ts">
import { computed } from 'vue'
import { dormApi, STAY_TYPE_LABEL } from '../dormApi'
import { fmtDateTime, useLoader } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const state = useLoader(() => dormApi.my())
const data = computed(() => state.data.value)
const current = computed(() => data.value?.current ?? null)
const activeDays = computed(() => current.value ? Math.max(1, Math.floor((Date.now() - current.value.startsAt) / 86400000)) : 0)
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 宿舍</p>
      <h1>我的宿舍</h1>
      <p>查看当前床位、入住时长与历史住宿记录；调宿与退宿由后勤在住宿台账中办理。</p>
    </div>
  </header>

  <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
  <div class="sc-loading" v-else-if="state.loading.value">正在读取住宿信息…</div>
  <template v-else-if="data">
    <section class="sc-card">
      <header>
        <h2>{{ data.studentName || data.studentId }}</h2>
        <span class="sc-chip" :class="data.inDorm ? 'ok' : 'neutral'">{{ data.inDorm ? '在住' : '当前无在住床位' }}</span>
      </header>
      <div class="sc-kv" v-if="current">
        <div><span>宿舍楼</span><b>{{ current.buildingCode || '—' }}</b></div>
        <div><span>房间</span><b>{{ current.roomCode }} · {{ current.roomName }}</b></div>
        <div><span>床位</span><b>{{ current.bedCode }} 号床</b></div>
        <div><span>楼层</span><b>{{ current.floorNo ?? '—' }} 层</b></div>
        <div><span>入住时间</span><b>{{ fmtDateTime(current.startsAt) }}</b></div>
        <div><span>已住</span><b>{{ activeDays ? activeDays + ' 天' : '—' }}</b></div>
        <div><span>入住类型</span><b>{{ STAY_TYPE_LABEL[current.stayType || ''] || current.stayType || '入住' }}</b></div>
        <div><span>备注</span><b>{{ current.changeReason || '—' }}</b></div>
      </div>
      <div class="sc-empty" v-else>
        当前没有在住床位。如需入住或调宿，请联系后勤宿管在「住宿办理」中登记。
      </div>
    </section>

    <section class="sc-card">
      <header><h2>住宿记录</h2><span class="sc-note">含入住与调宿产生的记录</span></header>
      <div class="sc-empty" v-if="!data.history.length">暂无住宿历史。</div>
      <table class="sc-table" v-else>
        <thead><tr><th>房间 / 床位</th><th>入住时间</th><th>退宿时间</th><th>类型</th><th>状态</th></tr></thead>
        <tbody>
          <tr v-for="row in data.history" :key="row.id">
            <td>{{ row.roomCode }} · {{ row.bedCode }} 号床</td>
            <td>{{ fmtDateTime(row.startsAt) }}</td>
            <td>{{ row.endsAt ? fmtDateTime(row.endsAt) : '—' }}</td>
            <td>{{ STAY_TYPE_LABEL[row.stayType || ''] || '—' }}</td>
            <td><span class="sc-chip" :class="row.active ? 'ok' : 'neutral'">{{ row.active ? '在住' : '已结束' }}</span></td>
          </tr>
        </tbody>
      </table>
    </section>
  </template>
</template>
