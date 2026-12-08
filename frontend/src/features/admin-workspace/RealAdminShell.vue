<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronDown, ChevronRight, PanelLeftClose, PanelLeftOpen, Search, Menu, Bell, LogOut, CircleUserRound, X, CheckCircle2, ArrowUpRight, Sparkles } from 'lucide-vue-next'
import { adminGroups, adminGroupFor, adminImage, campusMascot, campusEmblem } from './navigation'
import { campusRoles, type Role } from '../../platform'
import { catalog } from '../../pages/catalog'
import { realSession } from '../../services/realSession'
import AdminAiDrawer from './AdminAiDrawer.vue'

const props=defineProps<{active:string; pages:string[]; error:string}>()
const emit=defineEmits<{role:[Role]; logout:[]}>()
const router=useRouter(), query=ref(''), mobileOpen=ref(false), collapsed=ref(false)
const selected=ref<string>(adminGroupFor(props.active)?.id??'overview')
const group=computed(()=>adminGroupFor(props.active))
const title=computed(()=>props.active==='A02'?'智慧运营指挥中心':catalog[props.active]?.title??'管理工作台')
const canAi=computed(()=>realSession.value?.activeRole==='admin' && realSession.value.permissions.includes('identity:admin') && realSession.value.permissions.includes('identity:write'))
const visibleGroups=computed(()=>adminGroups.map(g=>({...g,pages:g.pages.filter(p=>props.pages.includes(p)&&(!query.value.trim()||g.title.includes(query.value.trim())||(catalog[p]?.title??'').includes(query.value.trim())||p.toLowerCase().includes(query.value.trim().toLowerCase())))})).filter(g=>g.pages.length))
const extra=computed(()=>props.pages.filter(p=>!adminGroupFor(p)))
const isCockpit=computed(()=>props.active==='A02'&&realSession.value?.activeRole==='admin')
watch(()=>props.active,p=>{selected.value=adminGroupFor(p)?.id??'overview';mobileOpen.value=false;query.value=''})
function selectGroup(id:string,pages:readonly string[]){
 if(collapsed.value)collapsed.value=false
 if(pages.length===1){void router.push('/p/'+pages[0]);return}
 selected.value=selected.value===id?'':id
}
function searchEnter(){const first=visibleGroups.value[0]?.pages[0];if(query.value.trim()&&first)void router.push('/p/'+first)}
function ai(){window.dispatchEvent(new Event('campus:open-admin-ai'))}
</script>
<template>
  <div class="enterprise-shell" :class="{'enterprise-collapsed':collapsed,'enterprise-cockpit-shell':isCockpit}">
    <button v-if="mobileOpen" class="enterprise-mobile-shade" aria-label="关闭管理导航" @click="mobileOpen=false"/>
    <aside class="enterprise-sidebar" :class="{'mobile-open':mobileOpen}">
      <RouterLink to="/p/A02" class="enterprise-brand"><img :src="campusEmblem" alt="节律校园标识"><span><strong>节律校园</strong><small>CADENCE CAMPUS</small></span></RouterLink>
      <div class="enterprise-side-caption"><span>管理控制台</span><button type="button" :aria-label="mobileOpen?'关闭管理导航':collapsed?'展开导航':'收起导航'" @click="mobileOpen?mobileOpen=false:collapsed=!collapsed"><PanelLeftOpen v-if="!mobileOpen&&collapsed" :size="18"/><PanelLeftClose v-else :size="18"/></button></div>
      <form v-if="!collapsed" class="enterprise-search" role="search" @submit.prevent="searchEnter">
        <Search :size="15"/><input v-model="query" aria-label="搜索管理模块" placeholder="搜索业务模块"><button v-if="query" type="button" aria-label="清除搜索" @click="query=''"><X :size="14"/></button>
      </form>
      <nav class="enterprise-nav" aria-label="管理业务导航">
        <div v-for="g in visibleGroups" :key="g.id" class="enterprise-nav-group" :class="{current:g.pages.some(p=>p===active)}">
          <button type="button" class="enterprise-group-button" :title="g.title" :aria-expanded="selected===g.id||!!query.trim()" @click="selectGroup(g.id,g.pages)">
            <component :is="g.icon" :size="18" stroke-width="1.8" aria-hidden="true"/><span>{{g.id==='overview'?'运营驾驶舱':g.title}}</span>
            <ChevronDown v-if="g.pages.length>1" class="enterprise-chevron" :class="{rotated:selected===g.id||!!query.trim()}" :size="14"/>
          </button>
          <ul v-if="!collapsed&&g.pages.length>1&&(selected===g.id||query.trim())"><li v-for="p in g.pages" :key="p"><RouterLink :to="'/p/'+p">{{catalog[p]?.title??p}}</RouterLink></li></ul>
        </div>
        <RouterLink v-for="p in extra" :key="p" :to="'/p/'+p" class="enterprise-extra-link">{{catalog[p]?.title??p}}</RouterLink>
        <p v-if="!visibleGroups.length&&!extra.length" class="enterprise-empty-nav">没有匹配的模块</p>
      </nav>
      <button v-if="canAi" class="enterprise-side-ai" type="button" @click="ai"><img :src="campusMascot" alt=""><span><strong>节律 AI</strong><small>智能行政助理</small></span><Sparkles :size="15"/></button>
      <div class="enterprise-side-footer"><span class="live-dot"/><span>真实数据服务</span><small>ECUT</small></div>
    </aside>
    <div class="enterprise-body">
      <header class="enterprise-topbar">
        <button class="enterprise-menu" type="button" aria-label="打开管理导航" @click="collapsed=false;mobileOpen=true"><Menu :size="22"/></button>
        <div class="enterprise-breadcrumb"><span>管理控制台</span><ChevronRight :size="14"/><span>{{group?.title??'管理模块'}}</span></div>
        <div class="enterprise-top-actions">
          <span class="enterprise-live"><CheckCircle2 :size="14"/> 真实接口</span>
          <RouterLink v-if="pages.includes('M35')" to="/p/M35" class="enterprise-icon-button" title="消息中心" aria-label="消息中心"><Bell :size="19"/></RouterLink>
          <div class="enterprise-user"><CircleUserRound :size="24"/><div><strong>{{realSession?.displayName}}</strong><small>{{realSession?campusRoles[realSession.activeRole]:''}}</small></div></div>
          <select v-if="realSession&&realSession.roles.length>1" :value="realSession.activeRole" aria-label="切换授权身份" @change="emit('role',($event.target as HTMLSelectElement).value as Role)"><option v-for="role in realSession.roles" :key="role" :value="role">{{campusRoles[role]}}</option></select>
          <button class="enterprise-icon-button" type="button" aria-label="退出登录" title="退出登录" @click="emit('logout')"><LogOut :size="19"/></button>
        </div>
      </header>
      <p v-if="error" class="enterprise-shell-error" role="alert">{{error}}</p>
      <div v-if="!isCockpit" class="enterprise-page-intro">
        <div><div class="enterprise-eyebrow">{{active}} <span> / </span> {{title}}</div><h1>{{group?.title??title}}</h1><p>{{group?.description??'节律校园 · 业务管理'}} · 数据来自真实接口</p></div>
        <img v-if="group?.asset" :src="adminImage(group.asset)" alt="" loading="lazy">
        <img v-else-if="group?.id==='ai'" class="enterprise-intro-cat" :src="campusMascot" alt="节律校园橘猫助手" loading="lazy">
      </div>
      <slot/>
      <footer class="enterprise-footer"><span>节律校园</span><span>统一身份认证 · 真实业务服务</span></footer>
    </div>
    <AdminAiDrawer v-if="canAi" :key="realSession?.accountId+':'+realSession?.activeRole"/>
  </div>
</template>
<style src="./enterprise-admin.css"></style>
