<script setup lang="ts">
import { computed, watch } from 'vue'
import { buildingLabel, roomBuilding, roomFloor } from '../services/roomInventory'
import type { Room } from '../services/types'

const props = defineProps<{ rooms: Room[]; requiredLocation?: boolean; withNumber?: boolean }>()
const building = defineModel<string>('building', { required: true })
const floor = defineModel<string>('floor', { required: true })
const number = defineModel<string>('number', { default: '' })
const buildings = computed(() => [...new Set(props.rooms.map(roomBuilding))])
const floors = computed(() => [...new Set(props.rooms.filter(room => !building.value || roomBuilding(room) === building.value)
  .map(roomFloor).filter(Boolean))].sort((a,b) => Number(a) - Number(b)))
watch(floors, values => {
  if (!props.requiredLocation && floor.value && !values.includes(floor.value)) floor.value = ''
})
</script>

<template>
  <div v-if="requiredLocation" class="room-wayfinding">
    <div class="wayfinding-group" role="group" aria-label="教学楼">
      <span>教学楼</span>
      <div class="wayfinding-options">
        <button v-for="name in buildings" :key="name" type="button" :aria-pressed="building === name" @click="building = name">{{ buildingLabel(name) }}</button>
      </div>
    </div>
    <div class="wayfinding-group" role="group" aria-label="楼层">
      <span>楼层</span>
      <div v-if="floors.length" class="wayfinding-options">
        <button v-for="level in floors" :key="level" type="button" :aria-label="level + ' 层'" :aria-pressed="floor === level" @click="floor = level">{{ level }}F</button>
      </div>
      <span v-else>未标注楼层</span>
    </div>
  </div>
  <div v-else class="form-grid room-filters">
    <label>教学楼
      <select v-model="building">
        <option v-if="!requiredLocation" value="">全部教学楼</option>
        <option v-for="name in buildings" :key="name" :value="name">{{ buildingLabel(name) }}</option>
      </select>
    </label>
    <label>楼层
      <select v-model="floor">
        <option v-if="!requiredLocation || !floors.length" value="">全部楼层</option>
        <option v-for="level in floors" :key="level" :value="level">{{ level }} 层</option>
      </select>
    </label>
    <label v-if="withNumber">教室门牌
      <input v-model="number" type="search" placeholder="例如 619" inputmode="numeric">
    </label>
  </div>
</template>
