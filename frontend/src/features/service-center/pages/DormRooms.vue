<script setup lang="ts">
import { computed, ref } from 'vue'
import { dormApi, type DormRoomView } from '../dormApi'
import { fmtDay, useLoader, useRouterLink, errorText } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const building = ref('')
const page = ref(1)
const size = 12
const state = useLoader(() => dormApi.rooms({ building: building.value.trim() || undefined, page: page.value, size }))
const rooms = computed(() => state.data.value?.items ?? [])
const detail = ref<DormRoomView | null>(null)
const detailError = ref('')
const loadingDetail = ref(false)

const open = async (spaceId: string) => {
  loadingDetail.value = true
  detailError.value = ''
  try {
    detail.value = await dormApi.room(spaceId)
  } catch (e) {
    detail.value = null
    detailError.value = errorText(e)
  } finally {
    loadingDetail.value = false
  }
}
const search = () => { page.value = 1; void state.reload() }
const go = (delta: number) => { page.value = Math.max(1, page.value + delta); void state.reload() }
const occupancy = (room: DormRoomView) => room.capacity ? Math.min(100, Math.round(room.occupiedCount / room.capacity * 100)) : 0
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>后勤 · 宿舍资源</p>
      <h1>宿舍资源</h1>
      <p>按楼栋查看房间容量、在住人数与床位明细；空床可直接进入住宿办理。</p>
    </div>
    <button class="secondary" type="button" @click="nav.go('A21')">住宿办理台账</button>
  </header>

  <section class="sc-card">
    <header>
      <h2>房间台账</h2>
      <form class="sc-actions" @submit.prevent="search">
        <input v-model="building" placeholder="楼栋编码，如 D1" style="min-width:180px">
        <button class="secondary" type="submit">筛选</button>
      </form>
    </header>

    <div class="sc-error" v-if="state.error.value"><span>{{ state.error.value }}</span><button class="secondary" type="button" @click="state.reload()">重试</button></div>
    <div class="sc-loading" v-else-if="state.loading.value">正在读取宿舍房间…</div>
    <div class="sc-empty" v-else-if="!rooms.length">暂无宿舍房间数据（宿舍楼与房间属于空间主数据，需 A 的空间台账提供）。</div>
    <div class="sc-grid" v-else>
      <article class="sc-card" v-for="room in rooms" :key="room.spaceId" style="padding:16px">
        <header>
          <div>
            <h3>{{ room.roomCode }}</h3>
            <div class="sc-note">{{ room.roomName }} · {{ room.buildingCode || '—' }} 栋 {{ room.floorNo ?? '—' }} 层</div>
          </div>
          <span class="sc-chip" :class="room.enabled ? 'info' : 'neutral'">{{ room.enabled ? '启用' : '停用' }}</span>
        </header>
        <div class="sc-metric" style="border:0;padding:0">
          <small>在住 {{ room.occupiedCount }} / 容量 {{ room.capacity ?? room.bedCount }}</small>
          <div class="sc-meter"><i :style="{ width: occupancy(room) + '%' }"></i></div>
        </div>
        <div class="sc-actions" style="margin-top:12px">
          <button class="secondary" type="button" @click="open(room.spaceId)">床位明细</button>
          <button class="text-btn" type="button" @click="nav.go('A21', { room: room.roomCode })">办理入住</button>
        </div>
      </article>
    </div>
    <div class="sc-pager" v-if="state.data.value?.total">
      <span>共 {{ state.data.value.total }} 间 · 第 {{ page }} / {{ Math.max(1, Math.ceil(state.data.value.total / size)) }} 页</span>
      <div class="sc-actions">
        <button class="secondary" type="button" :disabled="page <= 1" @click="go(-1)">上一页</button>
        <button class="secondary" type="button" :disabled="page * size >= state.data.value.total" @click="go(1)">下一页</button>
      </div>
    </div>
  </section>

  <section class="sc-card" v-if="detail || loadingDetail || detailError">
    <header>
      <h2>{{ detail ? detail.roomCode + ' 床位明细' : '床位明细' }}</h2>
      <button class="text-btn" type="button" @click="detail = null; detailError = ''">关闭</button>
    </header>
    <div class="sc-error" v-if="detailError"><span>{{ detailError }}</span></div>
    <div class="sc-loading" v-else-if="loadingDetail">读取中…</div>
    <template v-else-if="detail">
      <div class="sc-beds">
        <div class="sc-bed" v-for="bed in detail.beds" :key="bed.bedId" :class="{ occupied: bed.occupied, off: !bed.enabled }">
          <b>{{ bed.bedCode }} 号床</b>
          <small v-if="bed.occupied">{{ bed.studentName || bed.studentId }}<br>{{ fmtDay(bed.occupiedSince) }} 入住</small>
          <small v-else>空床 · 可办理入住</small>
          <button class="text-btn" type="button" v-if="!bed.occupied && detail.enabled" @click="nav.go('A21', { bed: bed.bedId, room: detail.roomCode })">办理入住</button>
        </div>
      </div>
    </template>
  </section>
</template>
