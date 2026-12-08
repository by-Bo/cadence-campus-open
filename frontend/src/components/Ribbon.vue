<script setup lang="ts">
import { computed } from 'vue'
import { Check } from 'lucide-vue-next'
import type { Segment } from '../services/types'
import { clock, NOW } from '../services/time'
const props=defineProps<{segments:Segment[];today?:boolean;start?:number;end?:number;disabled?:boolean}>()
defineEmits<{pick:[number]}>()
const labels:Record<Segment['kind'],string>={free:'空闲',pending:'待审核',closed:'停用',reserved:'已占用',teaching:'教学'}
const first = () => props.segments[0]?.start ?? 480
const last = () => props.segments.at(-1)?.end ?? 1260
const position = (minute: number) => Math.max(0, Math.min(100, (minute - first()) / (last() - first()) * 100)) + '%'
const selected = (s: Segment) => props.start !== undefined && props.end !== undefined &&
  s.kind === 'free' && props.start >= s.start && props.end <= s.end
const interactive = computed(() => props.start !== undefined && props.end !== undefined)
const selectionVisible = computed(() => interactive.value && Number.isFinite(props.start) && Number.isFinite(props.end) &&
  props.end! > props.start! && props.end! > first() && props.start! < last())
const usableSelection = computed(() => props.segments.some(selected) && (!props.today || props.start! >= NOW))
const currentVisible = computed(() => props.today && props.segments.length && NOW >= first() && NOW < last())
const ticks = computed(() => {
  const hours = [first()]
  for (let minute = Math.ceil((first() + 1) / 120) * 120; minute < last(); minute += 120) {
    // Omit a tick immediately beside an endpoint.
    if (minute - first() >= 60 && last() - minute >= 60) hours.push(minute)
  }
  return [...hours, last()]
})
const segmentLabel = (s: Segment) => clock(s.start) + '–' + clock(s.end) + ' ' + labels[s.kind]
const kinds = computed(() => [...new Set(props.segments.map(segment => segment.kind))])
</script>
<template>
<div class="ribbon-wrap" :class="{ 'ribbon-booking': interactive }">
  <div v-if="interactive && currentVisible" class="ribbon-clock" aria-hidden="true" :style="{left:'clamp(45px, '+position(NOW)+', calc(100% - 45px))'}"><span>现在 {{ clock(NOW) }}</span></div>
  <div class="ribbon" :aria-hidden="interactive ? undefined : true">
    <template v-for="s in segments" :key="s.start">
      <button v-if="interactive && s.kind==='free'" type="button" class="ribbon-segment free ribbon-pick" :style="{flexGrow:s.end-s.start}" :disabled="disabled || (today && s.end <= NOW)" :aria-label="segmentLabel(s)" :title="segmentLabel(s)" @click="$emit('pick',s.start)"></button>
      <span v-else class="ribbon-segment" :class="s.kind" :style="{flexGrow:s.end-s.start}" :title="segmentLabel(s)" aria-hidden="true"><small v-if="interactive && s.end-s.start>=90">{{ labels[s.kind] }}</small></span>
    </template>
    <span v-if="selectionVisible" class="ribbon-selection" :class="{ 'ribbon-conflict': !usableSelection }" :style="{left:position(start!),right:'calc(100% - '+position(end!)+')'}" aria-hidden="true">
      <span v-if="interactive && end!-start!>=75"><Check v-if="usableSelection" :size="15"/> {{ usableSelection ? '已选' : '冲突' }}</span>
    </span>
    <i v-if="currentVisible" class="needle" :style="{left:position(NOW)}" aria-hidden="true"></i>
  </div>
  <div v-if="interactive" class="axis ribbon-ticks" aria-hidden="true"><span v-for="(tick,index) in ticks" :key="tick" :class="{ 'tick-optional': index%2===1 && index!==ticks.length-1 }" :style="{left:position(tick)}">{{ clock(tick) }}</span></div>
  <div v-else class="axis">
    <span>{{ clock(first()) }}</span>
    <span v-if="today && NOW >= first() && NOW < last()" class="ribbon-current" :style="{left:position(NOW)}">现在 {{ clock(NOW) }}</span>
    <span>{{ clock(last()) }}</span>
  </div>
  <details v-if="interactive" class="ribbon-disclosure">
    <summary><span>查看时段列表</span><span class="ribbon-legend" aria-hidden="true"><span v-for="kind in kinds" :key="kind"><i :class="kind"></i>{{ labels[kind] }}</span></span></summary>
    <div class="slot-list"><template v-for="s in segments" :key="s.start">
      <button v-if="s.kind==='free'" type="button" class="slot-label free" :aria-pressed="selected(s)" :disabled="disabled || (today && s.end <= NOW)" @click="$emit('pick',s.start)"><span>{{clock(s.start)}}–{{clock(s.end)}}</span><small>空闲</small></button>
      <span v-else class="slot-label" :class="s.kind"><span>{{clock(s.start)}}–{{clock(s.end)}}</span><small>{{labels[s.kind]}}</small></span>
    </template></div>
  </details>
  <div v-else class="slot-list"><template v-for="s in segments" :key="s.start">
    <span class="slot-label" :class="s.kind"><span>{{clock(s.start)}}–{{clock(s.end)}}</span><small>{{labels[s.kind]}}</small></span>
  </template></div>
</div>
</template>
