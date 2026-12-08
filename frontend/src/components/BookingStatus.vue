<script setup lang="ts">
import { CheckCircle2, CircleAlert, CircleX, Clock, PlayCircle } from 'lucide-vue-next'
import { bookingLabels } from '../services/schedule'
import type { Receipt } from '../services/types'

defineProps<{ status: Receipt['status'] }>()
const icons = {
  pending: Clock, confirmed: CheckCircle2, in_use: PlayCircle, completed: CheckCircle2,
  rejected: CircleX, cancelled: CircleX, no_show: CircleAlert, expired: CircleAlert,
}
</script>

<template>
  <span class="status-pill booking-status" :data-status="status">
    <component :is="icons[status]" :size="15" aria-hidden="true"/>{{ bookingLabels[status] }}
  </span>
</template>
