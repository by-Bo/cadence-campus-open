<script setup lang="ts">
import { computed, defineAsyncComponent } from 'vue'
import './service-center.css'

const props = defineProps<{ page: string }>()

const views: Record<string, ReturnType<typeof defineAsyncComponent>> = {
  M14: defineAsyncComponent(() => import('./pages/LeaveApply.vue')),
  M15: defineAsyncComponent(() => import('./pages/LeaveList.vue')),
  M16: defineAsyncComponent(() => import('./pages/LeaveDetail.vue')),
  M17: defineAsyncComponent(() => import('./pages/DormMy.vue')),
  M33: defineAsyncComponent(() => import('./pages/FeedbackSubmit.vue')),
  M34: defineAsyncComponent(() => import('./pages/FeedbackList.vue')),
  A18: defineAsyncComponent(() => import('./pages/LeaveAdminList.vue')),
  A19: defineAsyncComponent(() => import('./pages/LeaveAdminDetail.vue')),
  A20: defineAsyncComponent(() => import('./pages/DormRooms.vue')),
  A21: defineAsyncComponent(() => import('./pages/DormStays.vue')),
  A33: defineAsyncComponent(() => import('./pages/FeedbackAdmin.vue')),
  A36: defineAsyncComponent(() => import('./pages/Analytics.vue')),
}

const view = computed(() => views[props.page])
const ownHeading = computed(() => !/^(A21|A33)$/.test(props.page))
</script>

<template>
  <section class="sc">
    <component :is="view" v-if="view" :own-heading="ownHeading" />
    <div v-else class="sc-empty">该页面尚未接入事务中心组件。</div>
  </section>
</template>
