<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { Activity, AlertTriangle, ArrowUpRight, Bell, CalendarDays, ChartNoAxesCombined, CheckCircle2, ChevronRight, CircleUserRound, Clock3, GraduationCap, LayoutGrid, Maximize2, Minimize2, RefreshCw, ShieldCheck, UsersRound, Wrench, Building2, Inbox, Sparkles } from 'lucide-vue-next'
import { portalApi, type PortalWorkbench } from '../../services/apiContracts'
import { request, type PageResult } from '../../services/api'
import { analyticsApi, type OverviewView, type AlertBoard, type MetricCard } from '../service-center/analyticsApi'
import { realSession } from '../../services/realSession'
import { clock } from '../../services/time'
import { adminImage, adminGroups, campusMascot, campusEmblem } from './navigation'
import { defaultAccess } from '../../pages/access'

type CountKey='accounts'|'enabled'|'spaces'|'courses'|'reservations'|'repairs'|'leaves'|'feedbacks'
const plans:{key:CountKey;path:string;page:string;extra?:Record<string,boolean>}[]=[
 {key:'accounts',path:'/api/admin/accounts',page:'A03'},
 {key:'enabled',path:'/api/admin/accounts',page:'A03',extra:{enabled:true}},
 {key:'spaces',path:'/api/admin/spaces',page:'A06'},
 {key:'courses',path:'/api/admin/courses',page:'A11'},
 {key:'reservations',path:'/api/admin/reservations',page:'A27'},
 {key:'repairs',path:'/api/admin/repairs',page:'A22'},
 {key:'leaves',path:'/api/admin/leaves',page:'A18'},
 {key:'feedbacks',path:'/api/admin/feedbacks',page:'A33'}
]
const counts=ref<Partial<Record<CountKey,number>>>({})
const unavailable=ref<string[]>([]), countErrors=ref<CountKey[]>([])
const workbench=ref<PortalWorkbench|null>(null), overview=ref<OverviewView|null>(null), alerts=ref<AlertBoard|null>(null)
const busy=ref(false), updated=ref<number|null>(null), alive=ref(true)
const trendBusy=ref(false)
type TrendPoint={day:string;submitted:number|null;closed:number|null}
const trend=ref<TrendPoint[]>([])
const shown=ref<HTMLElement>()
const presentation=ref(false), nativeFull=ref(false), showCampus=ref<'campus-overview'|'campus-model'>('campus-overview')
const canAi=computed(()=>realSession.value?.activeRole==='admin'&&realSession.value.permissions.includes('identity:admin')&&realSession.value.permissions.includes('identity:write'))
const allow=(code:string)=>!!realSession.value&&defaultAccess(code,realSession.value.activeRole)
const suffix=new URL(import.meta.env.BASE_URL+'images/admin/cockpit-background.webp',document.baseURI).href
const countText=(value:number|undefined)=>value===undefined?'—':value.toLocaleString('zh-CN')
const cardDefs=[
 {key:'accounts' as const,label:'统一账号总数',sub:'身份治理 · 账号台账',icon:UsersRound,page:'A03'},
 {key:'spaces' as const,label:'校园空间台账',sub:'空间资源 · 全部条目',icon:Building2,page:'A06'},
 {key:'courses' as const,label:'课程档案',sub:'教学管理 · 全部记录',icon:GraduationCap,page:'A11'},
 {key:'reservations' as const,label:'资源预约记录',sub:'资源调度 · 累计记录',icon:CalendarDays,page:'A27'},
 {key:'repairs' as const,label:'后勤维修工单',sub:'后勤保障 · 累计记录',icon:Wrench,page:'A22'},
 {key:'leaves' as const,label:'学生请假记录',sub:'学生事务 · 累计记录',icon:LayoutGrid,page:'A18'}
]
const cards=computed(()=>cardDefs.filter(c=>allow(c.page)))
const metrics=computed(()=>overview.value?.metrics??[])
const metric=(code:string)=>metrics.value.find(m=>m.code===code)
const ratio=(m:MetricCard|undefined)=>m&&m.state!=='NO_DATA'&&m.value!==null&&Number.isFinite(Number(m.value))?Number(m.value):null
const percent=(r:number|null)=>r===null?'—':(r*100).toFixed(1)+'%'
const activeRatio=computed(()=>counts.value.accounts!==undefined&&counts.value.accounts>0&&counts.value.enabled!==undefined?Math.min(1,Math.max(0,counts.value.enabled/counts.value.accounts)):null)
const disabledCount=computed(()=>counts.value.accounts!==undefined&&counts.value.enabled!==undefined?Math.max(0,counts.value.accounts-counts.value.enabled):undefined)
const ratioCards=computed(()=>[
 {code:'RESERVATION_OCCUPANCY_RATE',name:'预约占用率',color:'#42bdff'},
 {code:'CHECKIN_USAGE_RATE',name:'核销使用率',color:'#45d5c0'},
 {code:'REPAIR_COMPLETION_RATE',name:'工单完成率',color:'#4ba6f2'},
 {code:'FEEDBACK_CLOSE_RATE',name:'反馈办结率',color:'#54dba3'},
 {code:'AI_UNRESOLVED_RATE',name:'问答未解决率',color:'#edb563'}
].map(x=>({...x,metric:metric(x.code),value:ratio(metric(x.code))})))
const dateRange=computed(()=>overview.value?overview.value.from.slice(5).replace('-','.')+' — '+overview.value.through.slice(5).replace('-','.'): '最近 7 天')
const messages=computed(()=>{
 const data=workbench.value?.sections.messages
 if(!data||typeof data!=='object'||!('items' in data)||!Array.isArray(data.items))return []
 return (data.items as Record<string,unknown>[]).slice(0,4)
})
const messageTotal=computed(()=>{
 const data=workbench.value?.sections.messages
 return data&&typeof data==='object'&&'total' in data&&typeof data.total==='number'?data.total:null
})
const serverDate=computed(()=>workbench.value?.home?.date??overview.value?.through??'—')
const timeText=computed(()=>updated.value?new Date(updated.value).toLocaleTimeString('zh-CN',{hour12:false}):'尚未获取')
const maxTrend=computed(()=>Math.max(1,...trend.value.flatMap(p=>[p.submitted??0,p.closed??0])))
const chartDays=computed(()=>trend.value.map((p,i)=>({...p,x:31+i*48})))
const dailyTally=computed(()=>trend.value.length>0&&trend.value.every(p=>p.submitted!==null)?trend.value.reduce((a,p)=>a+(p.submitted??0),0):null)
const quickGroups=computed(()=>adminGroups.filter(g=>['identity','academic','resource','students','facilities'].includes(g.id)).map(g=>({...g,target:g.pages.find(p=>allow(p))})).filter(g=>g.target))
const allReady=computed(()=>updated.value!==null&&!unavailable.value.length&&!countErrors.value.length)
function openAi(){window.dispatchEvent(new Event('campus:open-admin-ai'))}
async function totalCount(path:string,extra?:Record<string,boolean>){
 const r=await request<PageResult<unknown>>(path,{query:{page:1,size:1,...extra}})
 if(!Number.isInteger(r.total)||r.total<0)throw new Error('统计口径不可用')
 return r.total
}
let epoch=0
async function reload(withTrend=false){
 if(busy.value)return
 const run=++epoch
 busy.value=true
 const availablePlans=plans.filter(p=>allow(p.page))
 const calls:Promise<unknown>[]=[portalApi.workbench(),analyticsApi.overview(),analyticsApi.alerts(),...availablePlans.map(p=>totalCount(p.path,p.extra))]
 const result=await Promise.allSettled(calls)
 if(!alive.value||run!==epoch)return
 const errors:string[]=[]
 const w=result[0]; if(w?.status==='fulfilled'){workbench.value=w.value as PortalWorkbench;errors.push(...workbench.value.unavailable)}else{workbench.value=null;errors.push('岗位工作台')}
 const o=result[1]; if(o?.status==='fulfilled')overview.value=o.value as OverviewView;else{overview.value=null;errors.push('运营指标')}
 const a=result[2]; if(a?.status==='fulfilled')alerts.value=a.value as AlertBoard;else{alerts.value=null;errors.push('风险预警')}
 const next:Partial<Record<CountKey,number>>={}, failed:CountKey[]=[]
 availablePlans.forEach((p,i)=>{let resultItem=result[i+3];if(resultItem?.status==='fulfilled')next[p.key]=resultItem.value as number;else failed.push(p.key)})
 counts.value=next;countErrors.value=failed;unavailable.value=errors
 if(result.some(x=>x.status==='fulfilled'))updated.value=Date.now();else updated.value=null
 busy.value=false
 if(withTrend&&overview.value)void loadTrend(overview.value.through)
}
async function loadTrend(through:string){
 if(trendBusy.value)return
 trendBusy.value=true
 try{
 const end=new Date(through+'T12:00:00Z')
 if(!Number.isFinite(end.valueOf()))return
 const days=Array.from({length:7},(_,i)=>new Date(end.valueOf()-(6-i)*86400000).toISOString().slice(0,10))
 const result=await Promise.allSettled(days.map(day=>analyticsApi.overview({from:day,through:day})))
 if(!alive.value)return
 trend.value=result.map((r,i)=>{
  if(r.status!=='fulfilled')return {day:days[i]!,submitted:null,closed:null}
  const m=r.value.metrics.find(m=>m.code==='FEEDBACK_CLOSE_RATE')
  return {day:days[i]!,submitted:typeof m?.denominator==='number'?m.denominator:null,closed:typeof m?.numerator==='number'?m.numerator:null}
 })
 }finally{if(alive.value)trendBusy.value=false}
}
let interval:number|undefined
function identityChange(){void reload(false)}
function fullscreenChanged(){if(nativeFull.value&&!document.fullscreenElement){presentation.value=false;nativeFull.value=false}}
async function togglePresentation(){
 if(presentation.value){presentation.value=false;if(nativeFull.value&&document.fullscreenElement)await document.exitFullscreen().catch(()=>{});nativeFull.value=false;return}
 presentation.value=true
 if(document.documentElement.requestFullscreen)try{await document.documentElement.requestFullscreen();nativeFull.value=true}catch{nativeFull.value=false}
}
function handleKey(e:KeyboardEvent){if(e.key==='Escape'&&presentation.value&&!nativeFull.value)presentation.value=false}
onMounted(()=>{void reload(true);interval=window.setInterval(()=>{if(!document.hidden)void reload(false)},60_000);window.addEventListener('campus:identity-changed',identityChange);document.addEventListener('fullscreenchange',fullscreenChanged);window.addEventListener('keydown',handleKey)})
onUnmounted(()=>{alive.value=false;++epoch;if(interval)clearInterval(interval);window.removeEventListener('campus:identity-changed',identityChange);document.removeEventListener('fullscreenchange',fullscreenChanged);window.removeEventListener('keydown',handleKey);if(nativeFull.value&&document.fullscreenElement)void document.exitFullscreen().catch(()=>{})})
</script>

<template>
  <section ref="shown" class="campus-cockpit" :class="{presentation}" :style="{'--cockpit-bg':'url('+suffix+')'}" aria-label="校园智慧运营指挥中心">
    <header class="cockpit-header">
      <div class="cockpit-brand"><img :src="campusEmblem" alt="节律校园标识"><div><small>CADENCE · CADENCE OPERATIONS</small><h1>智慧校园运营指挥中心</h1><span>节律校园</span></div></div>
      <div class="cockpit-tools">
        <div class="cockpit-clock"><span>{{serverDate}}</span><small><Clock3 :size="12"/> 更新 {{timeText}}</small></div>
        <button class="cockpit-button" type="button" :disabled="busy" @click="reload(true)" aria-label="刷新运营数据"><RefreshCw :size="15" :class="{'spinning':busy}"/>刷新</button>
        <button class="cockpit-button primary-display" type="button" @click="togglePresentation"><Minimize2 v-if="presentation" :size="15"/><Maximize2 v-else :size="15"/>{{presentation?'退出大屏':'全屏大屏'}}</button>
      </div>
    </header>
    <div class="cockpit-meta"><span class="cockpit-live" :class="{degraded:updated!==null&&!allReady}"><i/>{{updated===null?(busy?'正在连接服务端':'数据尚未连接'):allReady?'真实数据已连接':'部分数据暂不可用'}}</span><span>按当前授权范围统计 · 自动刷新 60 秒</span><span>指标周期 {{dateRange}}</span></div>
    <div v-if="unavailable.length||countErrors.length" class="cockpit-warning" role="status"><AlertTriangle :size="15"/> 部分接口未返回数据；未返回数值以“—”表示，已成功的模块独立展示。</div>
    <div class="cockpit-kpis">
      <RouterLink v-for="(c,i) in cards" :key="c.key" :to="'/p/'+c.page" class="cockpit-kpi">
        <div class="kpi-top"><component :is="c.icon" :size="18" :stroke-width="1.6"/><span>{{c.label}}</span><ArrowUpRight :size="13"/></div>
        <strong :class="{'unavailable-number':counts[c.key]===undefined}">{{busy&&updated===null?'…':countText(counts[c.key])}}</strong>
        <span>{{c.sub}}</span><div class="kpi-accent" :class="'accent-'+i"/>
      </RouterLink>
    </div>
    <div class="cockpit-board">
      <div class="cockpit-column">
        <section class="cockpit-panel identity-overview">
          <header><span><ShieldCheck :size="16"/>身份治理</span><RouterLink to="/p/A03" aria-label="查看统一账号管理"><ChevronRight :size="16"/></RouterLink></header>
          <div class="identity-chart">
            <div class="account-ring" :style="{'--ring-pct':(activeRatio??0)*100+'%'}"><div><strong>{{percent(activeRatio)}}</strong><span>账号启用率</span></div></div>
            <dl><div><dt><i class="legend-blue"/>启用账号</dt><dd>{{countText(counts.enabled)}}</dd></div><div><dt><i class="legend-muted"/>停用账号</dt><dd>{{countText(disabledCount)}}</dd></div><div><dt>合计</dt><dd>{{countText(counts.accounts)}}</dd></div></dl>
          </div>
          <p class="panel-foot">基于账号管理接口 · 全部账号</p>
        </section>
        <section class="cockpit-panel ratio-panel">
          <header><span><ChartNoAxesCombined :size="16"/>业务运营效率</span><RouterLink to="/p/A36" aria-label="查看业务统计"><ChevronRight :size="16"/></RouterLink></header>
          <div class="ratio-rows"><div v-for="r in ratioCards" :key="r.code" class="ratio-row">
            <div><span>{{r.name}}</span><strong :style="{color:r.value===null?'#8ea3bc':r.color}">{{percent(r.value)}}</strong></div>
            <div class="ratio-track" :title="r.metric?.formula??'该指标未返回'"><i v-if="r.value!==null" :style="{width:Math.min(100,Math.max(0,r.value*100))+'%',background:r.color}"/></div>
            <small v-if="r.value===null">{{r.metric?'统计期内无有效样本':'暂未取得指标'}}</small>
          </div></div>
          <p class="panel-foot">真实同口径数据 · {{dateRange}}</p>
        </section>
      </div>
      <section class="cockpit-panel campus-center">
        <header><span><Building2 :size="16"/>校园数字运营核心</span><span class="center-tag">CAMPUS OVERVIEW</span></header>
        <div class="center-caption"><span class="center-kicker">CAMPUS INFRASTRUCTURE</span><strong>全域服务协同</strong><small>教学 · 资源 · 学工 · 后勤 · 身份</small></div>
        <div class="campus-stage">
          <div class="campus-orbit" aria-hidden="true"/><div class="campus-radial-grid" aria-hidden="true"/>
          <img :src="adminImage(showCampus)" alt="基于校园建筑形象生成的概念沙盘" class="campus-model">
          <RouterLink v-if="allow('A11')" to="/p/A11" class="campus-pin pin-academic"><span class="pin-dot"/><span>教学</span></RouterLink>
          <RouterLink v-if="allow('A25')" to="/p/A25" class="campus-pin pin-resource"><span class="pin-dot"/><span>资源</span></RouterLink>
          <RouterLink v-if="allow('A18')" to="/p/A18" class="campus-pin pin-students"><span class="pin-dot"/><span>学工</span></RouterLink>
          <RouterLink v-if="allow('A22')" to="/p/A22" class="campus-pin pin-logistics"><span class="pin-dot"/><span>后勤</span></RouterLink>
        </div>
        <p class="campus-disclaimer">校园概念沙盘 · 非测绘地图 · 点击标签进入真实管理模块</p>
        <div class="campus-center-bottom">
          <div><span>可预约开放时长</span><strong>{{metric('BOOKABLE_MINUTES')?.value!=null?Number(metric('BOOKABLE_MINUTES')!.value).toLocaleString('zh-CN'):'—'}} <small>分钟</small></strong><small>统计周期内有效开放窗口</small></div>
          <button class="cockpit-button" @click="showCampus=showCampus==='campus-overview'?'campus-model':'campus-overview'"><LayoutGrid :size="15"/>切换沙盘</button>
        </div>
      </section>
      <div class="cockpit-column">
        <section class="cockpit-panel alert-panel">
          <header><span><AlertTriangle :size="16"/>运营风险预警</span><RouterLink to="/p/A36" aria-label="查看风险预警详情"><ChevronRight :size="16"/></RouterLink></header>
          <div class="alert-summary"><span>统计期内预警</span><strong>{{alerts===null?'—':alerts.alerts.length}}</strong></div>
          <ul v-if="alerts?.alerts.length" class="cockpit-alerts"><li v-for="(a,i) in alerts.alerts.slice(0,3)" :key="a.code+i"><i :class="a.level.toLowerCase()"/><span>{{a.message}}<small>{{a.spaceName||a.categoryCode||'业务预警'}} · {{a.count}} 次</small></span></li></ul>
          <div v-else class="cockpit-empty"><CheckCircle2 v-if="alerts" :size="32"/><AlertTriangle v-else :size="28"/><strong>{{alerts?'当前未发现预警':'预警数据暂不可用'}}</strong><span>{{alerts?'当前统计周期内未返回预警记录':'请刷新或前往统计中心'}}</span></div>
        </section>
        <section class="cockpit-panel message-panel">
          <header><span><Bell :size="16"/>业务消息</span><RouterLink to="/p/M35" aria-label="查看消息中心"><ChevronRight :size="16"/></RouterLink></header>
          <div class="alert-summary"><span>当前授权消息</span><strong>{{messageTotal===null?'—':messageTotal}}</strong></div>
          <ul v-if="messages.length" class="cockpit-messages"><li v-for="(m,i) in messages" :key="String(m.id??i)"><span>{{m.title??'业务消息'}}</span><small>{{m.status??(m.read?'已读':'待查看')}}</small></li></ul>
          <div v-else class="cockpit-empty"><Inbox :size="27"/><strong>{{messageTotal===0?'暂无消息':'消息列表暂未返回'}}</strong><span>已接入服务端消息中心</span></div>
        </section>
        <button v-if="canAi" class="cockpit-ai-panel" type="button" @click="openAi">
          <img :src="campusMascot" alt="节律校园橘猫助手">
          <div><span><Sparkles :size="13"/> CADENCE AI</span><strong>节律 AI 行政助理</strong><small>创建、查询、停用账号</small></div>
          <ArrowUpRight :size="17"/>
        </button>
      </div>
    </div>
    <div class="cockpit-bottom">
      <section class="cockpit-panel trend-panel">
        <header><span><Activity :size="16"/>意见反馈流转 · 最近 7 日</span><RouterLink to="/p/A36" aria-label="查看业务数据分析"><ChevronRight :size="16"/></RouterLink></header>
        <div class="trend-info"><div><strong>{{dailyTally===null?'—':dailyTally}}</strong><span>累计提交</span></div><div class="trend-legend"><span><i class="legend-blue"/>提交</span><span><i class="legend-green"/>办结</span></div></div>
        <div v-if="trendBusy&&!trend.length" class="trend-empty">正在获取每日指标…</div>
        <div v-else-if="!trend.some(p=>p.submitted!==null||p.closed!==null)" class="trend-empty">暂无可用的每日统计数据</div>
        <div v-else class="trend-chart">
          <svg viewBox="0 0 373 112" role="img" :aria-label="'最近七天每日反馈提交与办结统计：'+trend.map(p=>p.day+' 提交'+(p.submitted??'未返回')+' 办结'+(p.closed??'未返回')).join('；')">
            <g stroke="#26435b" stroke-width=".7"><line x1="23" x2="367" y1="18" y2="18"/><line x1="23" x2="367" y1="46" y2="46"/><line x1="23" x2="367" y1="74" y2="74"/></g>
            <text x="3" y="21" fill="#90a8c2" font-size="9">{{maxTrend}}</text><text x="8" y="77" fill="#90a8c2" font-size="9">0</text>
            <g v-for="p in chartDays" :key="p.day"><title>{{p.day}}：提交 {{p.submitted??'未返回'}}，办结 {{p.closed??'未返回'}}</title>
              <rect v-if="p.submitted!==null&&p.submitted>0" :x="p.x" :y="74-p.submitted/maxTrend*56" width="11" :height="p.submitted/maxTrend*56" rx="2" fill="#39b4f9"/>
              <rect v-if="p.closed!==null&&p.closed>0" :x="p.x+13" :y="74-p.closed/maxTrend*56" width="11" :height="p.closed/maxTrend*56" rx="2" fill="#53d3a6"/>
              <circle v-if="p.submitted===null" :cx="p.x+12" cy="72" r="2" fill="#edb563"/>
              <text :x="p.x+12" y="91" text-anchor="middle" fill="#a8bdd3" font-size="9">{{p.day.slice(5).replace('-','.')}}</text>
            </g>
          </svg>
          <p v-if="trend.some(p=>p.submitted===null)" class="panel-foot">金色点表示接口未返回；不以 0 填补。</p>
        </div>
      </section>
      <section class="cockpit-panel shortcut-panel">
        <header><span><LayoutGrid :size="16"/>核心业务快捷入口</span><span class="center-tag">MODULES</span></header>
        <div class="cockpit-shortcuts">
          <RouterLink v-for="g in quickGroups" :key="g.id" :to="'/p/'+g.target">
            <div class="shortcut-art"><img :src="adminImage(g.asset)" alt="" loading="lazy"></div>
            <span>{{g.title}}</span><ArrowUpRight :size="13"/>
          </RouterLink>
        </div>
      </section>
    </div>
    <footer class="cockpit-footer"><span>数据来源：节律校园真实业务 API · 不混用本地演示数据</span><span>CADENCE CAMPUS OPERATION CENTER</span></footer>
  </section>
</template>
<style src="./cockpit.css" scoped></style>
