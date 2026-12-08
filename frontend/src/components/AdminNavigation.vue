<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { CalendarDays, ChevronDown, GraduationCap, LayoutDashboard, Megaphone, Settings2, ShieldCheck, Wrench } from 'lucide-vue-next'

const props = defineProps<{
  active: string
  pages: [string, { title: string }][]
}>()

const groups = [
  { label: '账号与组织', icon: ShieldCheck, pages: ['A03', 'A04', 'A05'] },
  { label: '教务与学生事务', icon: GraduationCap, pages: ['A07', 'A11', 'A12', 'A13', 'A14', 'A15', 'A16', 'A17'] },
  { label: '空间与预约', icon: CalendarDays, pages: ['A06', 'A25', 'A26', 'A27'] },
  { label: '校园服务', icon: Wrench, pages: ['A22', 'A23', 'A24', 'A28', 'A29', 'A30', 'A31', 'A32'] },
  { label: '学生事务与服务', icon: GraduationCap, pages: ['A18', 'A19', 'A20', 'A21', 'A33', 'A36'] },
  { label: '发布与消息', icon: Megaphone, pages: ['A08', 'A09', 'A10', 'A34', 'A35'] },
  { label: '统计与设置', icon: Settings2, pages: ['A37', 'A38', 'A39', 'A40'] },
]

const allowed = computed(() => new Map(props.pages))
const visibleGroups = computed(() => groups.map(group => ({
  ...group, pages: group.pages.filter(code => allowed.value.has(code)),
})).filter(group => group.pages.length))
const open = ref('')
watch(() => props.active, code => {
  open.value = groups.find(group => group.pages.includes(code))?.label ?? ''
}, { immediate: true })
</script>

<template>
  <aside class="admin-side">
    <nav aria-label="管理模块">
      <RouterLink v-if="allowed.has('A02')" to="/p/A02" class="admin-side-home">
        <LayoutDashboard :size="19" aria-hidden="true"/>岗位工作台
      </RouterLink>
      <div v-for="(group, index) in visibleGroups" :key="group.label" class="admin-side-group" :class="{ current: group.pages.includes(active) }">
        <button type="button" :aria-expanded="open === group.label" :aria-controls="'admin-group-' + index" @click="open = open === group.label ? '' : group.label">
          <component :is="group.icon" :size="18" aria-hidden="true"/><span>{{ group.label }}</span><ChevronDown class="admin-chevron" :size="15" aria-hidden="true"/>
        </button>
        <ul v-show="open === group.label" :id="'admin-group-' + index">
          <li v-for="code in group.pages" :key="code"><RouterLink :to="'/p/' + code">{{ allowed.get(code)?.title }}</RouterLink></li>
        </ul>
      </div>
    </nav>
  </aside>
</template>
