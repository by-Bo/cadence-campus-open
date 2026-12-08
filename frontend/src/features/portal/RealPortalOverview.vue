<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { portalApi, type PortalHome, type PortalNotice, type PortalGuide, type PortalServiceEntry, type PortalWorkbench } from '../../services/apiContracts'
import { clock } from '../../services/time'
import { realModuleEnabled, usesLeaderRealApi } from '../../services/integrationMode'
import { campusRoles } from '../../platform'
import { realSession } from '../../services/realSession'
import AdminIdentityAssistant from '../real-campus/AdminIdentityAssistant.vue'
import AdminCockpit from '../admin-workspace/AdminCockpit.vue'
import { computed } from 'vue'

const props = defineProps<{ page: string }>()
const showCockpit=computed(()=>props.page==='A02'&&realSession.value?.activeRole==='admin')
const home = ref<PortalHome | null>(null)
const workbench = ref<PortalWorkbench>()
const notices = ref<PortalNotice[]>()
const guides = ref<PortalGuide[]>()
const serviceRows = ref<PortalServiceEntry[]>()
const failure = ref('')
const busy = ref(false)
const statusErrors = ref<string[]>([])
const pathFor = (entry: PortalServiceEntry) => {
  if (entry.code === 'notices') return '/p/M05'
  if (entry.code === 'guides') return '/p/M07'
  if (entry.code === 'assistant' && realModuleEnabled('ai')) return '/p/M37'
  if (usesLeaderRealApi(entry.code)) return '/p/'+entry.code
  return undefined
}
async function reload() {
  busy.value = true; failure.value = ''; statusErrors.value = []
  home.value = null; workbench.value = undefined; notices.value = undefined
  guides.value = undefined; serviceRows.value = undefined
  try {
    if (props.page === 'A02') {
      workbench.value = await portalApi.workbench()
      home.value = workbench.value.home
    } else {
      const result = await Promise.allSettled([
        props.page === 'M03' ? portalApi.home() : portalApi.services(),
        portalApi.notices({ page: 1, size: 3 }),
        portalApi.guides({ page: 1, size: 3 }),
      ])
      const primary = result[0]
      if (primary.status === 'fulfilled') {
        if (Array.isArray(primary.value)) serviceRows.value = primary.value
        else home.value = primary.value
      } else failure.value = primary.reason instanceof Error ? primary.reason.message : '服务暂不可用'
      if (result[1].status === 'fulfilled') notices.value = result[1].value.items
      else statusErrors.value.push('公告暂不可用')
      if (result[2].status === 'fulfilled') guides.value = result[2].value.items
      else statusErrors.value.push('指南暂不可用')
    }
  } catch (e) { failure.value = e instanceof Error ? e.message : '服务暂不可用' }
  finally { busy.value = false }
}
onMounted(()=>{if(!showCockpit.value)void reload()})
</script>

<template>
  <AdminCockpit v-if="showCockpit"/>
  <section v-else>
    <header class="portal-heading">
      <div class="kicker"><span class="accent-line"></span>校园服务 · 真实接口</div>
      <h1>{{ page==='M03' ? '校园首页' : page==='M04' ? '服务大厅' : '岗位工作台' }}</h1>
    </header>
    <AdminIdentityAssistant v-if="page==='A02' && realSession?.activeRole==='admin' && realSession.permissions.includes('identity:admin') && realSession.permissions.includes('identity:write')" @saved="reload"/>
    <button type="button" @click="reload" :disabled="busy">{{ busy ? '加载中…' : '刷新' }}</button>
    <p v-if="failure" class="portal-panel" role="alert">{{ failure }} · 不显示演示结果。</p>
    <p v-for="err in statusErrors" :key="err" class="portal-panel" role="status">{{ err }}</p>
    <article v-if="home" class="portal-panel">
      <h2>{{ home.name }} · {{ home.date }} · 第 {{ home.week }} 教学周</h2>
      <p>服务端当前时刻 {{ clock(home.now) }}</p>
      <h3>日程安排</h3>
      <ul class="portal-list">
        <li v-for="item in home.schedule" :key="item.id"><strong>{{ item.title }}</strong><p>{{ clock(item.start) }}–{{ clock(item.end) }} · {{ item.location }}</p></li>
      </ul>
      <p v-if="!home.schedule.length">当前没有日程记录。</p>
      <h3>预约进展</h3>
      <ul class="portal-list">
        <li v-for="item in home.receipts" :key="item.id"><strong>{{ item.purpose }}</strong><p>{{item.status}} · {{ item.date }} · {{ clock(item.start) }}</p></li>
      </ul>
      <p v-if="!home.receipts.length">当前没有预约记录。</p>
    </article>
    <article v-if="workbench" class="portal-panel">
      <h2>当前身份：{{ campusRoles[workbench.role] ?? workbench.role }}</h2>
      <p v-if="workbench.unavailable.length" role="status">待接入或暂不可用：{{ workbench.unavailable.join('、') }}</p>
      <details v-for="(value,name) in workbench.sections" :key="name">
        <summary>{{ name === 'messages' ? '消息' : name === 'metrics' ? '运营指标' : name }}</summary>
        <pre class="portal-body" style="white-space:pre-wrap">{{ JSON.stringify(value, null, 2) }}</pre>
      </details>
    </article>
    <article class="portal-panel" v-if="serviceRows">
      <h2>已开放服务</h2>
      <ul class="portal-list"><li v-for="entry in serviceRows" :key="entry.code">
        <RouterLink v-if="pathFor(entry)" :to="pathFor(entry)!">{{ entry.title }}</RouterLink>
        <span v-else>{{ entry.title }} · 前端模块待集成</span>
      </li></ul>
      <p v-if="!serviceRows.length">当前没有已开放服务。</p>
    </article>
    <div class="portal-grid">
      <article v-if="notices" class="portal-panel">
        <div class="section-head"><h2>校园公告</h2><RouterLink to="/p/M05">查看全部</RouterLink></div>
        <ul v-if="notices.length" class="portal-list"><li v-for="item in notices" :key="item.id"><RouterLink :to="{path:'/p/M06', query:{id:item.id}}">{{ item.title }}</RouterLink></li></ul>
        <p v-else>暂无公开公告。</p>
      </article>
      <article v-if="guides" class="portal-panel">
        <div class="section-head"><h2>办事指南</h2><RouterLink to="/p/M07">查看全部</RouterLink></div>
        <ul v-if="guides.length" class="portal-list"><li v-for="item in guides" :key="item.versionId"><RouterLink :to="{path:'/p/M08',query:{id:item.versionId}}">{{ item.title }} · v{{ item.versionNo }}</RouterLink></li></ul>
        <p v-else>暂无生效指南。</p>
      </article>
    </div>
  </section>
</template>
