import { createApp, h, defineComponent, defineAsyncComponent, type Component } from 'vue'
import { createPinia } from 'pinia'
import { createRouter, createWebHashHistory, createWebHistory, useRoute } from 'vue-router'
import App from './App.vue'
import {catalog} from './pages/catalog'
import {defaultAccess,landing} from './pages/access'
import { accountGate,pageAccess } from './features/academic/academic'
import {identity,signedIn,signOut} from './platform'
import { usesLeaderRealApi, leaderModuleForPage } from './services/integrationMode'
import { realSession, restoreRealSession, realModeActive } from './services/realSession'
import './style.css'
import './campus-theme.css'
import './interior-theme.css'
import './client-layout.css'

const resource = () => import('./pages/Resources.vue')
const login = () => import('./pages/Login.vue')
const academic = () => import('./features/academic/Academic.vue')
const operations = () => import('./features/operations/Operations.vue')
const portal = () => import('./features/portal/Portal.vue')
const home = () => import('./pages/Home.vue')
const reservation = () => import('./pages/Reservation.vue')
const realRoomBooking = defineAsyncComponent(() => import('./features/real-campus/RealRoomBooking.vue'))
const realTimetable = defineAsyncComponent(() => import('./features/academic/RealTimetable.vue'))
const realTeachingAttendance = defineAsyncComponent(() => import('./features/academic/RealTeachingAttendance.vue'))
const realPortal = defineAsyncComponent(() => import('./features/portal/RealModuleGate.vue'))
const serviceCenter = defineAsyncComponent(() => import('./features/service-center/ServiceCenter.vue'))
const realOperations = defineAsyncComponent(() => import('./features/operations/RealOperations.vue'))
const liveBusiness = defineAsyncComponent(() => import('./features/real-campus/RealBusinessPages.vue'))
const realRecovery = defineAsyncComponent(() => import('./features/real-campus/RealPasswordRecovery.vue'))
const realPending = defineAsyncComponent(() => import('./features/real-campus/RealPending.vue'))
function integratedPage(page:string, loader:()=>Promise<{default:Component}>) {
  const demoPage = defineAsyncComponent(loader)
  return defineComponent({ setup(){ const current = useRoute(); return ()=>{
    if (page==='M02' && (current.query.real==='1'||(current.query.demo!=='1'&&realModeActive.value))) return h(realRecovery)
    if (usesLeaderRealApi(page) && realSession.value) {
      const sessionKey = realSession.value.accountId + ':' + realSession.value.activeRole + ':' + page
      if (page === 'M03') return h(demoPage, { live: true, key: sessionKey })
      if (page === 'M13' && realSession.value.activeRole === 'teacher') return h(realTeachingAttendance, { key: sessionKey })
      if (page === 'M09' || page === 'M10') return h(realTimetable, { page, key: sessionKey })
      if (page === 'M22' || page === 'M23') return h(realRoomBooking, { page, key: sessionKey })
      const module = leaderModuleForPage(page)
      return h(module==='portal'||module==='ai'?realPortal:module==='service-center'?serviceCenter:module==='operations'?realOperations:liveBusiness,{page,key:sessionKey})
    }
    if (realModeActive.value || usesLeaderRealApi(page)) return h(realPending,{page})
    return h(demoPage,{page})
  }}})
}
const groups = [
  {component:resource,pages:'M22 M24 M25 A02 A06 A25 A26 A27'},
  {component:academic,pages:'M02 M09 M10 M11 M12 M13 M14 M15 M16 M17 M38 M39 M40 A03 A04 A05 A07 A11 A12 A13 A14 A15 A16 A17 A18 A19 A20 A21 A40'},
  {component:operations,pages:'M18 M19 M20 M21 M26 M27 M28 M29 M30 M31 M32 M33 M34 A22 A23 A24 A28 A29 A30 A31 A32 A33'},
  {component:portal,pages:'M04 M05 M06 M07 M08 M35 M36 M37 A08 A09 A10 A34 A35 A36 A37 A38 A39'},
  {component:home,pages:'M03'},
  {component:reservation,pages:'M23'},
]
const router = createRouter({
  history: import.meta.env.MODE === 'tomcat' ? createWebHashHistory() : createWebHistory(),
  routes: [
    { path: '/p/M01', alias: '/login', name: 'M01', component: login, props: { page: 'M01' }, meta: { title: '统一身份认证', code: 'M01' } },
    { path: '/p/A01', name: 'A01', component: login, props: { page: 'A01' }, meta: { title: '统一身份认证', code: 'A01' } },
    { path: '/', name: 'home', component: integratedPage('M03',home), meta: { title: '校园首页',code:'M03' } },
    { path: '/reservation', name: 'reservation', component:integratedPage('M23',reservation), meta: { title: '场地预约',code:'M23' } },
    ...groups.flatMap(group=>group.pages.split(' ').map(page=>({path:'/p/'+page,name:page,component:integratedPage(page,group.component),props:{page},meta:{title:catalog[page]?.title,code:page}}))),
    { path: '/denied', component:{render:()=>h('section',{class:'paper admin-panel'},[h('h1','无法访问此页面'),h('p','当前身份没有此页面权限。可使用导航进入已授权功能。')])},meta:{title:'无访问权限',code:'denied'} },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior(to, from) {
    if (to.path === from.path && ['A02', 'A27'].includes(String(to.meta.code))) return false
    return { top: 0 }
  },
})
router.beforeEach(async to=>{
  const code=String(to.meta.code??'')
  if(['M01','M02','A01','denied'].includes(code))return true
  // Real views never consult the local demo account or fabricate credentials.
  // Their gate blocks missing credentials; server-side authorization remains authoritative.
  await restoreRealSession()
  if (realSession.value) {
    if (realSession.value.mustChangePassword) return { path:'/login', query:{real:'1'} }
    if (!defaultAccess(code,realSession.value.activeRole)) return '/denied'
    return true
  }
  if(realModeActive.value || usesLeaderRealApi(code)) return { path:code.startsWith('A')?'/p/A01':'/login',query:{real:'1',redirect:to.fullPath} }
  if(!signedIn.value) {
    if (code === 'M03') return '/login'
    return { path: '/p/'+(code.startsWith('A') || code === 'M21' ? 'A01' : 'M01'), query: { redirect: to.fullPath } }
  }
  const gate=accountGate()
  if(gate==='disabled'){signOut();return '/p/'+(code.startsWith('A')?'A01':'M01')}
  if(gate==='password' && !['M40','A40'].includes(code))return '/p/'+(landing(identity.value.role).startsWith('/p/A')?'A40':'M40')
  if(!(pageAccess(code,identity.value.role)??defaultAccess(code,identity.value.role)))return '/denied'
  return true
})
router.afterEach(to => { document.title = to.meta.title + ' · 节律校园' })
createApp(App).use(createPinia()).use(router).mount('#app')
