<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { campusApi, portalApi, type PortalHome, type PortalServiceEntry } from '../../services/apiContracts'
import { realSession } from '../../services/realSession'
import { usesLeaderRealApi } from '../../services/integrationMode'
import { defaultAccess } from '../../pages/access'
import { addDays, clock, OPEN, CLOSE } from '../../services/time'
import ServiceDirectory from './ServiceDirectory.vue'
import { serviceLink, type ServicePreview } from './serviceDirectory'

const entries = ref<PortalServiceEntry[]>([])
const day = ref<PortalHome>()
const roomPreview = ref<{ count: number; date: string; start: number }>()
const failure = ref('')
const loading = ref(true)
const quickOrder = new Map(['M13', 'M14', 'M18', 'M24', 'M11', 'M12', 'M17'].map((code, index) => [code, index]))
const services = computed(() => {
  const role = realSession.value?.activeRole
  if (!role) return []
  return entries.value.filter(entry => entry.path === '/p/' + entry.code
      && usesLeaderRealApi(entry.code) && defaultAccess(entry.code, role))
    .sort((a, b) => (quickOrder.get(a.code) ?? quickOrder.size) - (quickOrder.get(b.code) ?? quickOrder.size))
    .map(entry => {
      const item = serviceLink(entry.code, entry.title)
      if (entry.code === 'M13' && role === 'teacher') {
        item.label = entry.title
        item.detail = '按课次发布签到'
      }
      if (entry.code === 'M09' && day.value?.semesterId) item.to = { path: entry.path, query: { semester: day.value.semesterId } }
      if (entry.code === 'M22' && roomPreview.value) {
        const { date, start } = roomPreview.value
        item.to = { path: entry.path, query: { date, start, duration: 60 } }
      }
      return item
    })
})
const preview = computed<ServicePreview>(() => {
  const today = day.value
  const room = roomPreview.value
  return {
    lessons: today?.schedule.length,
    now: today?.now,
    nextLesson: today?.schedule.find(item => item.end > today.now),
    roomCount: room?.count,
    roomTime: room && today ? (room.date === today.date ? '今天' : '明天') + ' ' + clock(room.start) + ' 起 · 可连续使用 60 分钟' : undefined,
  }
})
async function load() {
  loading.value = true
  failure.value = ''
  try {
    entries.value = await portalApi.services()
  } catch (error) {
    failure.value = error instanceof Error ? error.message : '服务暂时无法加载'
    return
  } finally {
    loading.value = false
  }
  try {
    const today = await portalApi.home()
    day.value = today
    if (!services.value.some(item => item.code === 'M22')) return
    const nextHour = Math.max(OPEN, Math.ceil(today.now / 5) * 5)
    const date = nextHour + 60 > CLOSE ? addDays(today.date, 1) : today.date
    const start = date === today.date ? nextHour : OPEN
    const result = await campusApi.searchRooms({ date, start, duration: 60, people: 1, projector: false })
    roomPreview.value = { count: result.rooms.length, date, start }
  } catch {
    // Preview data is optional. Service links remain available.
  }
}
onMounted(() => void load())
</script>

<template>
  <ServiceDirectory :services="services" :preview="preview" :failure="failure" :loading="loading" compact @retry="load"/>
</template>
