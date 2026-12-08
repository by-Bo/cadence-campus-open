<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Popup as VanPopup } from 'vant'
import 'vant/lib/popup/style'
import { SlidersHorizontal, X, UserRound, Menu, LayoutGrid, CalendarDays, Bot, Bell, House, Monitor, Search, Smartphone } from 'lucide-vue-next'
import AdminNavigation from './components/AdminNavigation.vue'
import RealAdminShell from './features/admin-workspace/RealAdminShell.vue'
import CampusAiDrawer from './features/portal/CampusAiDrawer.vue'
import { useDemo } from './stores/demo'
import { campusRoles, clientMode, setClientMode, identity, messages, signedIn, signIn, signOut, type Role } from './platform'
import {accountGate,pageAccess} from './features/academic/academic'
import { catalog } from './pages/catalog'
import { defaultAccess,landing } from './pages/access'
import { rooms } from './services/campus'
import { findBuilding, matchesRoom, roomBuilding } from './services/roomInventory'
import { postedAnnouncements } from './features/portal/model'
import type { Room, Scenario } from './services/types'
import { campusApi, portalApi, type PortalNotice } from './services/apiContracts'
import { usesLeaderRealApi, realModuleEnabled, realPageCodes } from './services/integrationMode'
import { realSession, realModeActive, switchRealRole, logoutReal } from './services/realSession'
const demo = useDemo()
const brandIcon = import.meta.env.BASE_URL + 'cadence.svg'
const content = ref<HTMLElement>()
const campusPhoto = import.meta.env.BASE_URL + 'images/ecut-campus.webp'
const sceneryByPage: Record<string, string> = Object.fromEntries(Object.entries({
  gate: 'M22 M23 A06 A25 A26 A27',
  stone: 'M04 M05 M06 M07 M08 M24 M26 M27 M28 M29 M30 M31 M32 A08 A09 A10 A28 A29 A30 A31 A32',
  lab: 'M37 A35',
  academic: 'M09 M10 M11 M12 M13 M14 M15 M16 A07 A11 A12 A13 A14 A15 A16 A17 A18 A19',
  admin: 'A02 A03 A04 A05 A34 A36 A37 A38 A39 A40',
  life: 'M01 M02 A01 M17 M18 M19 M20 M21 M25 M33 M34 M35 M36 M38 M39 M40 A20 A21 A22 A23 A24 A33',
}).flatMap(([scene, pages]) => pages.split(' ').map(page => [page, scene])))
const visualMode = ref(localStorage.getItem('cadence.visuals') === 'simple' ? 'simple' : 'full')
watch(visualMode, mode => {
  document.documentElement.dataset.visuals = mode
  localStorage.setItem('cadence.visuals', mode)
}, { immediate: true })
watch(clientMode, mode => {
  document.documentElement.dataset.clientMode = mode
}, { immediate: true, flush: 'sync' })
const route = useRoute(), router=useRouter()
const expanded=ref(false)
const search=ref('')
const searchOpen=ref(false)
const realPage=computed(()=> !['M01','M02','A01'].includes(String(route.meta.code??'')) && (realModeActive.value || usesLeaderRealApi(String(route.meta.code??''))))
const livePages=computed(()=>realSession.value?realPageCodes().filter(code=>defaultAccess(code,realSession.value!.activeRole)):[])
const liveError=ref('')
const liveNavigate=(event:Event)=>{const code=(event.target as HTMLSelectElement).value;if(code)void router.push('/p/'+code)}
async function changeLiveRole(event:Event){try{liveError.value='';const session=await switchRealRole((event.target as HTMLSelectElement).value as Role);void router.push(landing(session.activeRole))}catch(e){liveError.value=e instanceof Error?e.message:'身份切换失败'}}
async function leaveLive(){try{await logoutReal()}catch{}finally{void router.push('/login?real=1')}}
watch(realSession,(session)=>{if(!session&&realModeActive.value&&!['M01','M02','A01'].includes(String(route.meta.code??'')))void router.push('/login?real=1')})
const realPeople = computed(() => realPage.value && !!realSession.value && ['student', 'teacher'].includes(realSession.value.activeRole))
const realHome = computed(() => realPeople.value && route.meta.code === 'M03')
const onReservation = computed(() => ['M22', 'M23', 'M24', 'M25'].includes(String(route.meta.code)))
const onMessages = computed(() => ['M35', 'M36'].includes(String(route.meta.code)))
const onServices = computed(() => !realHome.value && !onReservation.value && !onMessages.value && route.meta.code !== 'M37')
const onHome = computed(() => realHome.value || (!realPage.value && route.meta.code === 'M03' && signedIn.value))
const liveSearchRooms = ref<Room[]>([])
const liveSearchNotices = ref<PortalNotice[]>([])
const liveSearchBusy = ref(false)
const liveSearchFailed = ref(false)
let roomIndex: { day: string; result: Promise<Room[]> } | undefined
watch(realSession, () => {
  roomIndex = undefined
  liveSearchRooms.value = []
  liveSearchNotices.value = []
})
watch([realHome, realSession, searchOpen, search], ([enabled, , open, text], _, onCleanup) => {
  const term = text.trim()
  liveSearchBusy.value = false
  liveSearchFailed.value = false
  liveSearchNotices.value = []
  if (!enabled || !open || !term) return
  let current = true
  liveSearchBusy.value = true
  const timer = setTimeout(async () => {
    const date = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date())
    if (livePages.value.includes('M22') && roomIndex?.day !== date) {
      const result = campusApi.searchRooms({ date, duration: 5, people: 1, projector: false })
        .then(data => data.rooms.map(item => item.room))
      roomIndex = { day: date, result }
      void result.catch(() => { if (roomIndex?.result === result) roomIndex = undefined })
    }
    const [roomsResult, noticesResult] = await Promise.allSettled([
      roomIndex?.result ?? Promise.resolve([]), portalApi.notices({ page: 1, size: 5 }, term),
    ])
    if (!current) return
    liveSearchRooms.value = roomsResult.status === 'fulfilled' ? roomsResult.value : []
    liveSearchNotices.value = noticesResult.status === 'fulfilled' ? noticesResult.value.items : []
    liveSearchFailed.value = roomsResult.status === 'rejected' || noticesResult.status === 'rejected'
    liveSearchBusy.value = false
  }, 220)
  onCleanup(() => { current = false; clearTimeout(timer) })
})
const unread=computed(()=>messages.value.filter(item=>!item.read&&[identity.value.id,identity.value.role,'all'].includes(item.toRole)).length)
const canOpen=(page:string)=>pageAccess(page,identity.value.role)??defaultAccess(page,identity.value.role)
const searchMatches=computed(()=>{
  const term=search.value.trim().toLowerCase()
  if(!term) return []
  const pages=Object.entries(catalog).filter(([page,item])=>(realHome.value ? livePages.value.includes(page) : canOpen(page)) && item.title.toLowerCase().includes(term))
    .map(([page,item])=>({title:item.title,detail:'服务',to:'/p/'+page}))
  const normalized = term.normalize('NFKC').replace(/\s/g, '')
  const inventory = realHome.value ? liveSearchRooms.value : rooms
  const namedBuilding = findBuilding(normalized, [...new Set(inventory.map(roomBuilding))])
  const roomNumber = normalized.match(/\d{3}$/)?.[0]
  const venues=(realHome.value ? livePages.value.includes('M23') : canOpen('M23')) ? inventory.filter(room => room.enabled !== false && (
    [room.name,room.number,room.location,'教室',room.id].some(value=>value.toLowerCase().replace(/\s/g, '').includes(normalized)) ||
    (namedBuilding && matchesRoom(room, namedBuilding, '', roomNumber))
  ))
    .map(room=>({title:room.name,detail:'教室',to:'/reservation?room='+encodeURIComponent(room.id)})):[]
  const announcements = realHome.value ? liveSearchNotices.value : postedAnnouncements.value.filter(item=>item.title.toLowerCase().includes(term))
  const notices=(realHome.value ? livePages.value.includes('M06') : canOpen('M06')) ? announcements
    .map(item=>({title:item.title,detail:'公告',to:'/p/M06?id='+encodeURIComponent(item.id)})):[]
  return [...venues,...notices,...pages].slice(0,7)
})
function submitSearch(){
  if(searchMatches.value.length) void router.push(searchMatches.value[0]!.to)
}
function closeSearch(event:FocusEvent){
  const target=event.currentTarget as HTMLElement
  if(!target.contains(event.relatedTarget as Node|null)) searchOpen.value=false
}
const operationsPage=/^(M1[89]|M2[016789]|M3[0-4]|A2[23489]|A3[0-3])$/
const onAdmin=computed(()=>String(route.meta.code??'').startsWith('A'))
const activeCode = computed(() => String(route.meta.code ?? ''))
const interiorCampusPhoto = computed(() => import.meta.env.BASE_URL + 'images/ecut-hero-' + (sceneryByPage[activeCode.value] ?? 'life') + '.webp')
const isAuthPage = computed(() => ['M01', 'M02', 'A01'].includes(activeCode.value))
const isLoginPage = computed(() => ['M01', 'A01'].includes(activeCode.value))
const realAdminWorkspace = computed(() => realPage.value && !!realSession.value && !['student','teacher','technician'].includes(realSession.value.activeRole) && !isAuthPage.value)
const realStudentTeacherAiDrawer = computed(() => realPeople.value && !['M04', 'M37'].includes(activeCode.value))
const realCockpit = computed(() => activeCode.value==='A02' && realSession.value?.activeRole==='admin')
async function changeEnterpriseRole(role:Role){try{liveError.value='';const session=await switchRealRole(role);void router.push(landing(session.activeRole))}catch(e){liveError.value=e instanceof Error?e.message:'身份切换失败'}}
const adminWorkspace = computed(() => !realPage.value && onAdmin.value && signedIn.value && !isAuthPage.value)
const authorized=computed(()=>Object.entries(catalog).filter(([page])=>page!=='A01'&&page!=='M01'&&page!=='M02'&&page!=='M38'&&page!=='M40'&&(pageAccess(page,identity.value.role)??defaultAccess(page,identity.value.role))))
watch(()=>route.fullPath,()=>{expanded.value=false; searchOpen.value=false; search.value=''})
watch(()=>accountGate(),gate=>{
  if(realPage.value) return
  if(gate==='disabled' && signedIn.value)leave()
  if(gate==='password' && !['M01','M02','A01','M40','A40'].includes(String(route.meta.code)))void router.push(landing(identity.value.role).startsWith('/p/A')?'/p/A40':'/p/M40')
})
function changeRole(role:Role){
  signIn(role)
  settings.value=false
  void router.push(landing(role))
}
function leave(){
  const loginPage = ['student', 'teacher'].includes(identity.value.role) ? '/login' : '/p/A01'
  signOut()
  void router.push(loginPage)
}
const settings = ref(false)
const confirming = ref(false)
const opener = ref<HTMLButtonElement>()
const closer = ref<HTMLButtonElement>()
const modes: { value: Scenario; title: string; note: string }[] = [
  { value: 'normal', title: '正常预约', note: '提交后生成待审核记录。' },
  { value: 'conflict', title: '部分时段冲突', note: '首次提交 204 时模拟他人抢订，保留条件改订 206。' },
  { value: 'timeout', title: '响应超时', note: '保存预约后模拟超时，原样重试可取回原编号。' },
]
watch(settings, value => { if (!value) confirming.value = false })
async function resetDemo() { await demo.reset(); settings.value = false }
</script>
<template>
<a class="skip" href="#content" @click.prevent="content?.focus()">跳到正文</a>
<RealAdminShell v-if="realAdminWorkspace" :active="activeCode" :pages="livePages" :error="liveError" @role="changeEnterpriseRole" @logout="leaveLive">
  <main id="content" ref="content" class="enterprise-main interior-main" :class="{'enterprise-cockpit-main':realCockpit}" :data-page="activeCode" tabindex="-1">
    <RouterView :key="'real:' + route.path"/>
  </main>
</RealAdminShell>
<template v-else>
<header v-if="realPeople && realSession" class="mast" :class="realHome ? 'mast-campus' : 'mast-interior'"><div class="frame mast-inner live-home-nav" :class="{'dashboard-frame': realHome}">
  <RouterLink to="/" class="brand" aria-label="节律校园首页"><img :src="brandIcon" alt="">节律校园</RouterLink>
  <nav aria-label="主导航">
    <RouterLink to="/"><House :size="16"/>首页</RouterLink>
    <RouterLink to="/p/M04" :class="{'interior-nav-active': onServices}"><LayoutGrid :size="16"/>服务</RouterLink>
    <RouterLink v-if="livePages.includes('M22')" to="/p/M22" :class="{'interior-nav-active': onReservation}"><CalendarDays :size="16"/>预约</RouterLink>
    <RouterLink to="/p/M37"><Bot :size="16"/>助手</RouterLink>
    <RouterLink to="/p/M35" :class="{'interior-nav-active': onMessages}"><Bell :size="16"/>消息</RouterLink>
  </nav>
  <form v-if="realHome" class="mast-search" role="search" aria-label="校园搜索" @submit.prevent="submitSearch" @keydown.esc="searchOpen=false" @focusout="closeSearch">
    <label class="mast-search-field"><Search :size="19" aria-hidden="true"/><span class="sr-only">搜索服务、教室、公告</span><input v-model="search" type="search" placeholder="搜索服务、教室、公告…" @focus="searchOpen=true" @input="searchOpen=true"></label>
    <div v-if="searchOpen && search.trim()" class="mast-search-results">
      <RouterLink v-for="item in searchMatches" :key="item.to" :to="item.to">{{item.title}} <small>{{item.detail}}</small></RouterLink>
      <p v-if="!searchMatches.length" role="status">{{liveSearchBusy ? '正在查找…' : liveSearchFailed ? '部分搜索服务暂不可用。' : '没有匹配结果。'}}</p>
    </div>
  </form>
  <div class="account">
    <RouterLink to="/p/M38" class="mode-btn demo-trigger" aria-label="个人主页" :title="realSession.displayName"><UserRound :size="17"/><span class="demo-person">{{realSession.displayName}} · {{campusRoles[realSession.activeRole]}}</span></RouterLink>
    <select v-if="realSession.roles.length > 1" aria-label="切换授权身份" :value="realSession.activeRole" @change="changeLiveRole"><option v-for="role in realSession.roles" :key="role" :value="role">{{campusRoles[role]??role}}</option></select>
    <button class="mode-btn" type="button" @click="leaveLive">退出登录</button>
  </div>
  <p v-if="liveError" role="alert">{{liveError}}</p>
</div></header>
<header v-else-if="realPage" class="mast mast-interior"><div class="frame mast-inner" style="flex-wrap:wrap;gap:12px">
  <RouterLink :to="realSession?landing(realSession.activeRole):'/login?real=1'" class="brand"><img :src="brandIcon" alt=""><span class="interior-brand-copy">节律校园<small>CADENCE CAMPUS</small></span></RouterLink>
  <nav v-if="realSession" aria-label="真实模块导航"><RouterLink :to="['student','teacher'].includes(realSession.activeRole)?'/p/M04':'/p/A02'">服务工作台</RouterLink><RouterLink v-if="livePages.includes('M37')" to="/p/M37">智能助手</RouterLink><select aria-label="真实业务导航" :value="activeCode" @change="liveNavigate"><option value="">选择已接入服务</option><option v-for="code in livePages" :key="code" :value="code">{{catalog[code]?.title}}</option></select></nav>
  <span class="soft-tag">真实接口 · 服务端授权</span>
  <template v-if="realSession"><span>{{realSession.displayName}}</span><select aria-label="切换授权身份" :value="realSession.activeRole" @change="changeLiveRole"><option v-for="role in realSession.roles" :key="role" :value="role">{{campusRoles[role]??role}}</option></select><button class="secondary" @click="leaveLive">退出登录</button></template>
  <RouterLink v-else to="/login?real=1">真实登录</RouterLink><p v-if="liveError" role="alert">{{liveError}}</p>
</div></header>
<header v-else-if="!isLoginPage" class="mast" :class="{ 'mast-campus':onHome, 'mast-interior':!onHome }"><div class="frame mast-inner" :class="{ 'dashboard-frame':onHome, 'mast-workspace':adminWorkspace }">
  <RouterLink to="/" class="brand" aria-label="节律校园首页"><img :src="brandIcon" alt=""><template v-if="onHome">节律校园</template><span v-else class="interior-brand-copy">节律校园<small>CADENCE CAMPUS</small></span></RouterLink>
  <nav v-if="signedIn && !isAuthPage" aria-label="主导航">
    <template v-if="onAdmin"><RouterLink to="/p/A02"><LayoutGrid v-if="clientMode==='mobile'" :size="18"/>工作台</RouterLink><button class="jump-nav" type="button" :aria-expanded="expanded" @click="expanded=!expanded"><Menu :size="16"/> 管理功能</button></template>
    <template v-else-if="identity.role==='student'"><RouterLink to="/"><House :size="16"/>首页</RouterLink><RouterLink to="/p/M04"><LayoutGrid :size="16"/>服务</RouterLink><RouterLink to="/reservation" :class="{ 'interior-nav-active': !onHome && activeCode === 'M23' }"><CalendarDays :size="16"/>预约</RouterLink><RouterLink to="/p/M37"><Bot :size="16"/>助手</RouterLink><RouterLink to="/p/M35"><Bell :size="18"/>消息<span v-if="unread" class="nav-count" :aria-label="unread+' 条未读消息'">{{unread>99?'99+':unread}}</span></RouterLink></template>
    <template v-else><RouterLink :to="landing(identity.role)"><LayoutGrid v-if="clientMode==='mobile'" :size="18"/>工作台</RouterLink><RouterLink to="/p/M35"><Bell v-if="clientMode==='mobile'" :size="18"/>消息</RouterLink><button class="jump-nav" type="button" :aria-expanded="expanded" @click="expanded=!expanded"><Menu v-if="clientMode==='mobile'" :size="18"/>功能</button></template>
  </nav>
  <form v-if="signedIn && !isAuthPage" class="mast-search" role="search" aria-label="校园搜索" @submit.prevent="submitSearch" @keydown.esc="searchOpen=false" @focusout="closeSearch">
    <label class="mast-search-field"><Search :size="19" aria-hidden="true"/><span class="sr-only">搜索服务、教室、公告</span><input v-model="search" type="search" :placeholder="onHome ? '搜索服务、教室、公告…' : '搜索服务、教室'" @focus="searchOpen=true" @input="searchOpen=true"></label>
    <div v-if="searchOpen&&search.trim()" class="mast-search-results">
      <RouterLink v-for="item in searchMatches" :key="item.to" :to="item.to">{{item.title}} <small>{{item.detail}}</small></RouterLink>
      <p v-if="!searchMatches.length" role="status">没有匹配结果。</p>
    </div>
  </form>
  <div class="account">
    <button v-if="signedIn && !isAuthPage" ref="opener" class="mode-btn demo-trigger" @click="settings=true" aria-label="演示模式" title="演示模式">
      <SlidersHorizontal :size="16"/><span v-if="signedIn" class="demo-person">{{identity.name}} · {{campusRoles[identity.role]}}</span><span v-else>演示模式</span>
    </button>
    <RouterLink v-if="signedIn && !isAuthPage" class="avatar" :to="onAdmin?'/p/A40':'/p/M38'" title="个人设置" aria-label="个人设置"><UserRound :size="17"/></RouterLink>
    <RouterLink v-else class="mode-btn" :to="route.query.real==='1'?'/login?real=1':'/p/M01'">登录</RouterLink>
    <label v-if="onHome" class="visual-control"><Monitor :size="17"/><span class="sr-only">视觉效果</span><select v-model="visualMode"><option value="full">完整效果</option><option value="simple">简洁效果</option></select></label>
  </div>
</div></header>
<aside v-if="!realPage&&expanded&&signedIn" class="frame paper jump-panel" aria-label="角色功能列表"><div class="section-head"><h2>{{campusRoles[identity.role]}}</h2><button class="text-btn" @click="expanded=false">关闭菜单</button></div><div class="page-links"><RouterLink v-for="[page,item] in authorized" :key="page" :to="'/p/'+page">{{item.title}}</RouterLink></div></aside>
<div v-if="onHome" class="campus-scenery" aria-hidden="true"><img :src="campusPhoto" alt="" fetchpriority="high"></div>
<div v-else-if="!isLoginPage" class="interior-scenery" :class="{ 'interior-scenery-quiet': adminWorkspace || isAuthPage }" aria-hidden="true"><img v-if="!isAuthPage" :src="interiorCampusPhoto" alt="" fetchpriority="high"></div>
<div :class="{ 'workspace-layout': adminWorkspace }">
  <AdminNavigation v-if="adminWorkspace" :active="activeCode" :pages="authorized"/>
  <main id="content" ref="content" :class="{ 'frame main':!isLoginPage, 'login-main':isLoginPage, 'dashboard-frame dashboard-main':onHome, 'interior-main':!onHome&&!isLoginPage, 'interior-auth':isAuthPage&&!isLoginPage, 'live-campus-main':realPeople&&!realHome }" :data-page="activeCode" tabindex="-1">
    <div v-if="operationsPage.test(activeCode) && (!realPeople || !usesLeaderRealApi(activeCode))" class="page-heading"><h1>{{route.meta.title}}</h1></div>
    <figure v-if="isAuthPage && !isLoginPage" class="auth-campus">
      <img :src="interiorCampusPhoto" alt="节律校园示意图">
      <figcaption>节律校园</figcaption>
    </figure>
    <RouterView :key="realPage ? 'real:' + route.path : (route.meta.code==='M23'?route.fullPath:route.path) + ':' + identity.id + ':' + demo.revision"/>
  </main>
</div>
<footer v-if="!isLoginPage" class="frame footer" :class="{ 'dashboard-frame':onHome, 'workspace-footer':adminWorkspace }"><span>节律校园</span><span>校园服务平台<template v-if="!realPage && route.query.real !== '1'"> · 本地演示</template></span></footer>
<CampusAiDrawer v-if="realStudentTeacherAiDrawer"/>
</template>
<VanPopup v-if="!realPage && signedIn && !isAuthPage" v-model:show="settings" round position="bottom" class="demo-sheet" role="dialog" aria-modal="true" aria-label="演示设置" @opened="closer?.focus()" @closed="opener?.focus()" @keydown.esc="settings=false">
  <div class="heading-line"><h2>演示设置</h2><button ref="closer" class="icon-btn" aria-label="关闭演示设置" @click="settings=false"><X :size="20"/></button></div>
  <p class="muted">{{signedIn? campusRoles[identity.role]+' · '+identity.name:'尚未登录'}} · 11月25日 14:20</p>
  <div class="demo-client-options" role="group" aria-label="切换使用端"><button class="secondary" type="button" :aria-pressed="clientMode==='web'" @click="setClientMode('web')"><Monitor :size="16"/>网页端</button><button class="secondary" type="button" :aria-pressed="clientMode==='mobile'" @click="setClientMode('mobile')"><Smartphone :size="16"/>手机端</button></div>
  <label v-for="item in modes" :key="item.value" class="scenario"><input type="radio" name="scenario" :checked="demo.mode===item.value" @change="demo.setMode(item.value)"><span><strong>{{item.title}}</strong><small>{{item.note}}</small></span></label>
  <label class="field demo-role">演示身份<select :value="identity.role" @change="changeRole(($event.target as HTMLSelectElement).value as Role)"><option v-for="(label,role) in campusRoles" :key="role" :value="role">{{label}}</option></select></label>
  <button v-if="signedIn" type="button" class="text-btn" @click="settings=false;leave()">退出当前身份</button>
  <div class="sheet-foot"><button class="text-btn" @click="confirming=true">重置演示数据</button><button class="primary" @click="settings=false">完成</button></div>
  <div v-if="confirming" class="feedback warn"><strong>清除本机演示预约并恢复正常模式？</strong><div class="action-row"><button class="secondary" @click="confirming=false">取消</button><button class="primary" @click="resetDemo">确认重置</button></div></div>
</VanPopup>
</template>
