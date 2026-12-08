<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import './portal.css'
import { hasAccessToken } from '../../services/api'
import { realSession } from '../../services/realSession'
import RealPublications from './RealPublications.vue'
import RealAssistant from './RealAssistant.vue'
import RealServiceDirectory from './RealServiceDirectory.vue'
import RealPortalOverview from './RealPortalOverview.vue'
import RealAiKnowledge from './RealAiKnowledge.vue'

const props=defineProps<{ page: string }>()
const cockpitMode=computed(()=>props.page==='A02'&&realSession.value?.activeRole==='admin')
const tokenReady = ref(hasAccessToken())
const epoch = ref(0)
function refreshSession() {
  tokenReady.value = hasAccessToken()
  epoch.value += 1
}
onMounted(() => {
  window.addEventListener('campus:session-changed', refreshSession)
  window.addEventListener('campus:session-expired', refreshSession)
  // Do not remount a child on initial mount; only a changed credential invalidates data.
  if (tokenReady.value !== hasAccessToken()) refreshSession()
})
onUnmounted(() => {
  window.removeEventListener('campus:session-changed', refreshSession)
  window.removeEventListener('campus:session-expired', refreshSession)
})
</script>

<template>
  <div :class="cockpitMode?'cockpit-gate':'portal'">
    <section v-if="!tokenReady" class="portal-panel" role="alert">
      <h2>请重新登录</h2>
      <RouterLink to="/login?real=1">前往登录</RouterLink>
    </section>
    <template v-else>
      <RealAssistant v-if="page === 'M37'" :key="'assistant' + epoch"/>
      <RealAiKnowledge v-else-if="page === 'A35'" :key="'knowledge' + epoch"/>
      <RealServiceDirectory v-else-if="page === 'M04'" :key="'services' + epoch"/>
      <RealPortalOverview v-else-if="page === 'A02'" :key="page + epoch" :page="page"/>
      <RealPublications v-else :key="page + epoch" :page="page"/>
    </template>
  </div>
</template>
