<script setup lang="ts">
import { computed } from 'vue'
import { buildingLabel, roomBuilding } from '../services/roomInventory'
import type { Room } from '../services/types'

const props = defineProps<{ room: Room }>()
const building = computed(() => buildingLabel(roomBuilding(props.room)))
</script>

<template>
  <span class="room-tag" :title="room.location" aria-hidden="true">
    <small>{{ building }}</small>{{ room.number }}
  </span>
</template>
