<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import './portal.css'
import { ArrowUpRight, Bell, BookOpen } from 'lucide-vue-next'
import Assistant from './Assistant.vue'
import Messages from './Messages.vue'
import Publications from './Publications.vue'
import System from './System.vue'
import ServiceDirectory from './ServiceDirectory.vue'
import { serviceLink } from './serviceDirectory'
import { campus, rooms } from '../../services/campus'
import { clock, NOW, TODAY } from '../../services/time'
import type { EventItem } from '../../services/types'
import { postedAnnouncements, visiblePublications } from './model'
import { identity } from '../../platform'
import { defaultAccess } from '../../pages/access'
import { pageAccess } from '../academic/academic'

const props = defineProps<{ page: string }>()
const services = ['M09', 'M11', 'M14', 'M15', 'M17', 'M33', 'M34', 'M19', 'M29', 'M22', 'M05', 'M07', 'M37']
const directory = computed(() => services
  .filter(code => pageAccess(code, identity.value.role) ?? defaultAccess(code, identity.value.role))
  .map(code => serviceLink(code)))
const availableRooms = ref<number>()
const todayLessons = ref<EventItem[]>()
const nextLesson = computed(() => todayLessons.value?.find(item => item.end > NOW))
const guides = computed(() => visiblePublications.value.filter(item => item.kind === 'guide'))
onMounted(async () => {
  if (props.page !== 'M04') return
  try {
    const [home, availability] = await Promise.all([
      campus.getHome(),
      campus.getRoomAvailabilities(rooms.filter(room => room.enabled !== false).map(room => room.id), TODAY),
    ])
    todayLessons.value = home.schedule.filter(item => item.type === '课程')
    availableRooms.value = availability.filter(item => item.segments.some(segment => segment.kind === 'free' && segment.start <= NOW && segment.end >= NOW + 60)).length
  } catch {
    // Service links remain available while a preview cannot be loaded.
  }
})
</script>

<template>
<div class="portal">
  <ServiceDirectory v-if="page==='M04'" :services="directory" :preview="{
    roomCount: availableRooms,
    roomTime: availableRooms === undefined ? undefined : '演示时刻 ' + clock(NOW) + ' 起 · 可连续使用 60 分钟',
    lessons: todayLessons?.length,
    nextLesson,
    now: NOW,
  }">
    <div class="service-publications">
      <section class="portal-panel">
        <div class="section-head"><h2><Bell :size="19" aria-hidden="true"/>校园公告</h2><RouterLink to="/p/M05">查看全部 <ArrowUpRight :size="15" aria-hidden="true"/></RouterLink></div>
        <ul v-if="postedAnnouncements.length" class="portal-list"><li v-for="item in postedAnnouncements.slice(0,2)" :key="item.id"><RouterLink :to="{path:'/p/M06',query:{id:item.id}}">{{ item.title }}</RouterLink><small>{{ item.department }}</small></li></ul>
        <p v-else class="muted">暂无已发布公告。</p>
      </section>
      <section class="portal-panel">
        <div class="section-head"><h2><BookOpen :size="19" aria-hidden="true"/>办事指南</h2><RouterLink to="/p/M07">查看全部 <ArrowUpRight :size="15" aria-hidden="true"/></RouterLink></div>
        <ul v-if="guides.length" class="portal-list"><li v-for="item in guides.slice(0,2)" :key="item.id"><RouterLink :to="{path:'/p/M08',query:{id:item.id}}">{{ item.title }}</RouterLink><small>{{ item.department }} · v{{ item.version }}</small></li></ul>
        <p v-else class="muted">暂无已发布指南。</p>
      </section>
    </div>
  </ServiceDirectory>
  <Assistant v-else-if="page==='M37'"/>
  <Messages v-else-if="['M35','M36','A34'].includes(page)" :page="page"/>
  <Publications v-else-if="['M05','M06','M07','M08','A08','A09','A10','A35'].includes(page)" :page="page"/>
  <System v-else :page="page"/>
</div>
</template>
