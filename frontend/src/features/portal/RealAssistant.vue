<script setup lang="ts">
import { ref } from 'vue'
import type { RoomSearch } from '../../services/apiContracts'
import CampusAssistantHub from './CampusAssistantHub.vue'
import { useCampusAssistant } from './useCampusAssistant'

const { busy, send } = useCampusAssistant()
const showForm = ref(false)
const form = ref<{ date: string; start: string; duration: number | null; people: number | null; projector: boolean; building: string }>({
  date: '', start: '', duration: null, people: null, projector: false, building: '',
})

function manualSearch() {
  const { date, start, duration, people, projector, building } = form.value
  const overrides: Partial<RoomSearch> = { projector }
  if (date) overrides.date = date
  if (start) {
    const [h, m] = start.split(':').map(Number)
    overrides.start = h! * 60 + m!
  }
  if (duration != null) overrides.duration = duration
  if (people != null) overrides.people = people
  if (building.trim()) overrides.building = building.trim()
  void send('按照已确认的手动条件查询可用场地', overrides)
}
</script>

<template>
  <section class="assistant-page">
    <header class="portal-heading">
      <div class="kicker"><span class="accent-line"></span>校园智能服务 · 全站办事入口</div>
      <h1>节律 AI 办事助手</h1>
      <p>一句话查空教室、查个人课表、上传课表预检冲突、发起预约/报修/请假/活动报名与查询进度；所有提交均经确认并由业务后端核验执行。</p>
    </header>

    <div class="assistant-workspace">
      <article class="portal-panel" style="min-height: 560px; display: flex; flex-direction: column;">
        <CampusAssistantHub />
      </article>

      <article class="portal-panel">
        <div class="section-head">
          <h2>快捷条件筛选</h2>
          <button type="button" @click="showForm = !showForm">{{ showForm ? '收起条件' : '手动填写场地条件' }}</button>
        </div>
        <p class="muted" style="font-size: 13px; line-height: 1.6;">
          除了直接对话外，也可以在这里指定教室预约的精确日期、时段、人数与楼栋，查询结果会同步出现在左侧对话流并支持一键确认预约。
        </p>
        <form v-if="showForm" class="portal-fields" @submit.prevent="manualSearch">
          <label>日期<input type="date" v-model="form.date"></label>
          <label>开始时间<input type="time" step="300" v-model="form.start"></label>
          <label>时长（分钟）<input type="number" min="5" step="5" v-model.number="form.duration"></label>
          <label>人数<input type="number" min="1" v-model.number="form.people"></label>
          <label>楼栋编码<input v-model="form.building" placeholder="如 T3 / T4"></label>
          <label class="portal-check"><input type="checkbox" v-model="form.projector">需要投影</label>
          <button class="primary" :disabled="busy">按条件查询</button>
        </form>
      </article>
    </div>
  </section>
</template>
