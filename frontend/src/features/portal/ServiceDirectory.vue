<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowUpRight, CalendarDays, DoorOpen, Search } from 'lucide-vue-next'
import { clock } from '../../services/time'
import type { ServiceCategory, ServiceLink, ServicePreview } from './serviceDirectory'

const props = defineProps<{
  services: ServiceLink[]
  preview?: ServicePreview
  loading?: boolean
  failure?: string
  compact?: boolean
}>()
const emit = defineEmits<{ retry: [] }>()
const campusImage = import.meta.env.BASE_URL + 'images/ecut-service-plaza.webp'
const category = ref<ServiceCategory | ''>('')
const keyword = ref('')
const categories: ServiceCategory[] = ['教学', '空间', '事务', '生活']
const visibleCategories = computed(() => categories.filter(name => props.services.some(item => item.category === name)))
const normalized = (value: string) => value.normalize('NFKC').toLowerCase().replace(/\s/g, '')
const query = computed(() => normalized(keyword.value))
const featured = computed(() => !category.value && !query.value)
const spaces = computed(() => props.services.find(item => item.code === 'M22'))
const timetable = computed(() => props.services.find(item => item.code === 'M09'))
const matching = computed(() => props.services.filter(item =>
  (!category.value || item.category === category.value) &&
  (!query.value || normalized(item.label + item.detail + item.category).includes(query.value))))
const tiles = computed(() => featured.value ? matching.value.filter(item => item.code !== 'M09' && item.code !== 'M22') : matching.value)
function resetFilters() {
  category.value = ''
  keyword.value = ''
}
</script>

<template>
  <section class="service-directory" :class="{ 'service-directory-compact': compact }">
    <header class="portal-heading service-heading">
      <div>
        <div v-if="!compact" class="kicker"><span class="accent-line"></span>校园服务 <span class="english-kicker">SERVICES</span></div>
        <h1>服务大厅</h1>
      </div>
      <label class="service-search"><Search :size="20" aria-hidden="true"/><span class="sr-only">搜索服务</span><input v-model="keyword" type="search" placeholder="搜索服务名称或用途"></label>
    </header>

    <div v-if="visibleCategories.length" class="service-categories" role="group" aria-label="服务分类">
      <button type="button" :aria-pressed="!category" @click="category = ''">全部</button>
      <button v-for="name in visibleCategories" :key="name" type="button" :aria-pressed="category === name" @click="category = name">{{ name }}</button>
    </div>
    <p v-if="failure" class="portal-panel" role="alert">{{ failure }} <button type="button" class="secondary" @click="emit('retry')">重试</button></p>
    <p v-else-if="loading" class="portal-panel" role="status">正在读取可用服务…</p>
    <template v-else>
      <div v-if="featured && (spaces || timetable)" class="service-featured" :class="{ 'service-featured-single': !spaces || !timetable }">
        <RouterLink v-if="spaces" class="service-space-feature" :to="spaces.to">
          <img :src="campusImage" alt="" fetchpriority="high">
          <div class="service-feature-top"><DoorOpen :size="24" aria-hidden="true"/> 校园空间 <ArrowUpRight :size="23" aria-hidden="true"/></div>
          <div><h2>{{ spaces.label }}</h2><p>{{ preview?.roomTime || '查询空闲教室与开放时段' }}</p></div>
          <div class="service-space-number" v-if="preview?.roomCount !== undefined"><strong>{{ preview.roomCount }}</strong><span>间可用教室</span></div>
          <span class="service-feature-link">查看空教室 <ArrowUpRight :size="16" aria-hidden="true"/></span>
        </RouterLink>
        <RouterLink v-if="timetable" class="service-lesson-feature" :to="timetable.to">
          <div class="service-feature-top"><CalendarDays :size="24" aria-hidden="true"/> 今日教学 <ArrowUpRight :size="23" aria-hidden="true"/></div>
          <div><h2>{{ timetable.label }}</h2><p>{{ preview?.lessons === undefined ? '查看课表和课程资料' : preview.lessons ? '今天有 ' + preview.lessons + ' 节课' : '今天暂无课程' }}</p></div>
          <div v-if="preview?.nextLesson" class="service-lesson-preview">
            <span>{{ preview.now !== undefined && preview.nextLesson.start <= preview.now ? '当前课程' : '下一节课' }}</span>
            <strong>{{ preview.nextLesson.title }}</strong>
            <small>{{ clock(preview.nextLesson.start) }}–{{ clock(preview.nextLesson.end) }}<template v-if="preview.nextLesson.location"> · {{ preview.nextLesson.location }}</template></small>
          </div>
          <span v-else class="service-feature-link">查看课表 <ArrowUpRight :size="16" aria-hidden="true"/></span>
        </RouterLink>
      </div>
      <div v-if="!matching.length" class="portal-panel" role="status">
        {{ services.length ? '没有找到符合条件的服务。' : '当前没有可用服务。' }}
        <button v-if="services.length" class="secondary" type="button" @click="resetFilters">清除筛选</button>
      </div>
      <ul v-if="tiles.length" class="portal-grid portal-tiles">
        <li v-for="item in tiles" :key="item.code" :data-category="item.category">
          <RouterLink :to="item.to">
            <span class="service-tile-icon"><component :is="item.icon" :size="23" aria-hidden="true"/></span>
            <span class="service-tile-copy"><strong>{{ item.label }}</strong><span v-if="item.detail">{{ item.detail }}</span></span>
            <ArrowUpRight class="service-tile-arrow" :size="17" aria-hidden="true"/>
          </RouterLink>
        </li>
      </ul>
    </template>
    <slot v-if="featured && !failure && !loading"/>
  </section>
</template>
