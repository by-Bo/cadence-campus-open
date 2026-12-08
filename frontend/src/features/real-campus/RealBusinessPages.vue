<script setup lang="ts">
import { computed, ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { catalog } from '../../pages/catalog'
import { ApiError, request, hasAccessToken } from '../../services/api'
import { authApi } from '../../services/apiContracts'
import { bookingLabels } from '../../services/schedule'
import { clock } from '../../services/time'
import RealAdminActions from './RealAdminActions.vue'
import AdminIdentityAssistant from './AdminIdentityAssistant.vue'
import ScheduleImportReview from './ScheduleImportReview.vue'
import { realSession, logoutReal } from '../../services/realSession'
import { campusRoles, type Role } from '../../platform'
const props=defineProps<{page:string}>(); const route=useRoute(); const router=useRouter()
const records=ref<Record<string,unknown>[]>([]), loading=ref(false), error=ref(''), notice=ref(''), pageNo=ref(1), total=ref(0)
const date=ref(new Date().toLocaleDateString('en-CA',{timeZone:'Asia/Shanghai'})), semester=ref(''), target=ref(''),currentPassword=ref(''),newPassword=ref(''),phone=ref(''),email=ref('')
const pendingKey=ref(''), keyPayload=ref('')
const accountFilters=ref({accountNo:'',displayName:'',enabled:'',role:''})
const examClass=ref(''),examSpace=ref(''),examStart=ref(''),examEnd=ref('')
const profilePages=new Set(['M38','M39','M40','A40'])
const idArg=computed(()=>String(route.query.id??target.value??''))
const listPaths:Record<string,string>={A03:'/api/admin/accounts',A04:'/api/admin/roles',A05:'/api/admin/orgs',A06:'/api/admin/spaces',A37:'/api/admin/params',A38:'/api/admin/dicts',A39:'/api/admin/audit-logs',M24:'/api/mobile/reservations',M26:'/api/mobile/activities',M28:'/api/mobile/my-activities',A25:'/api/admin/resources',A27:'/api/admin/reservations',A28:'/api/admin/activities',M11:'/api/mobile/my-scores',M12:'/api/mobile/exams',A15:'/api/admin/exams',M13:'/api/mobile/attendance/tasks',A07:'/api/admin/semesters',A11:'/api/admin/courses',A12:'/api/admin/teaching-classes',A13:'/api/admin/schedules',A16:'/api/admin/attendance/tasks',A17:'/api/admin/attendance/records'}
const requiresId=new Set(['M25','M27','A26','A29','A30','A14'])
function path():string|undefined {
 const p=props.page,id=encodeURIComponent(idArg.value)
 if(profilePages.has(p))return '/api/mobile/me/profile'
 if(p==='M25'&&id)return '/api/mobile/reservations/'+id
 if(p==='M27'&&id)return '/api/mobile/activities/'+id
 if(p==='A26'&&id)return '/api/admin/resources/'+id+'/calendar'
 if(p==='A29'&&id)return '/api/admin/activities/'+id
 if(p==='A30'&&id)return '/api/admin/activities/'+id+'/signups'
 if(p==='A14'&&id)return '/api/admin/teaching-classes/'+id+'/scores'
 return listPaths[p]
}
function query(){if(props.page==='A03')return {page:pageNo.value,size:20,accountNo:accountFilters.value.accountNo.trim()||undefined,displayName:accountFilters.value.displayName.trim()||undefined,enabled:accountFilters.value.enabled===''?undefined:accountFilters.value.enabled==='true',role:accountFilters.value.role||undefined};if(props.page==='A26')return {date:date.value};if(['M12','A15'].includes(props.page))return {semesterId:semester.value||undefined,page:pageNo.value,size:20};return {page:pageNo.value,size:20}}
function normalize(data:unknown){if(Array.isArray(data)){records.value=data.filter(v=>v&&typeof v==='object') as Record<string,unknown>[];total.value=records.value.length;return}if(data&&typeof data==='object'){const d=data as Record<string,unknown>,list=d.items??d.records??d.rows??d.rooms??d.list??d.content;if(Array.isArray(list)){records.value=list.filter(v=>v&&typeof v==='object') as Record<string,unknown>[];total.value=Number(d.total??records.value.length);return}records.value=[d];total.value=1}else{records.value=[];total.value=0}}
let epoch=0
async function load(){const run=++epoch;error.value='';records.value=[];total.value=0;const url=path();if(!url)return;if(!hasAccessToken()){error.value='请先登录真实账号';return}loading.value=true;try{const data=await request<unknown>(url,{query:query()});if(run!==epoch)return;normalize(data);if(profilePages.has(props.page)){phone.value=String(records.value[0]?.phone??'');email.value=String(records.value[0]?.email??'')}}catch(e){if(run===epoch)error.value=e instanceof Error?e.message:'读取服务端失败'}finally{if(run===epoch)loading.value=false}}
watch(()=>[props.page,route.query.id,route.query.semester],()=>{pageNo.value=1;error.value='';notice.value='';target.value=String(route.query.id??'');if(route.query.semester)semester.value=String(route.query.semester);pendingKey.value='';keyPayload.value='';void load()},{immediate:true})
function refreshIdentity(){if(props.page==='A03')void load()}
onMounted(()=>window.addEventListener('campus:identity-changed',refreshIdentity))
onUnmounted(()=>window.removeEventListener('campus:identity-changed',refreshIdentity))
const labels:Record<string,string>={id:'内部编号',createdAt:'创建时间',updatedAt:'更新时间',accountNo:'账号',displayName:'姓名',name:'名称',title:'标题',status:'状态',roleCode:'角色编码',roleName:'角色',enabled:'启用',spaceId:'空间',roomId:'教室',roomCode:'房间编码',roomName:'房间名称',date:'日期',bizDate:'日期',start:'开始时间',end:'结束（分钟）',duration:'时长',startsAt:'开始',endsAt:'结束',purpose:'用途',capacity:'容量',quota:'名额',remainQuota:'剩余名额',courseName:'课程',teacherName:'教师',semesterName:'学期',semesterCode:'学期编码',courseCode:'课程代码',classCode:'教学班编码',total:'总分',gradeLevel:'等级',recordStatus:'考勤状态',taskStatus:'任务状态',taskId:'任务编号',phone:'电话',email:'邮箱',roles:'身份',scopes:'范围'}
const receiptPage = computed(() => ['M24', 'M25'].includes(props.page))
const cols=computed(()=>{if(receiptPage.value)return ['purpose','roomId','date','start','duration','status'];const all=[...new Set(records.value.flatMap(r=>Object.keys(r)))].filter(k=>!/(password|token|secret|hash)/i.test(k));return props.page==='A03'?['accountNo','displayName','roles','enabled','scopes','createdAt','id'].filter(k=>all.includes(k)):all.slice(0,12)})
const canCancelReceipt = (status: unknown) => status === 'pending' || status === 'confirmed'
const hasRowActions=computed(()=>props.page!=='A03' && (props.page!=='M25' || records.value.some(row => canCancelReceipt(row.status))))
function filterAccounts(){pageNo.value=1;void load()}
function resetAccountFilters(){accountFilters.value={accountNo:'',displayName:'',enabled:'',role:''};filterAccounts()}
function displayCell(k:string,v:unknown){if(receiptPage.value){if(k==='start'&&typeof v==='number')return clock(v);if(k==='duration'&&typeof v==='number')return v+' 分钟';if(k==='status')return bookingLabels[v as keyof typeof bookingLabels]??String(v??'—')}if(props.page==='A03'){if(k==='roles'&&Array.isArray(v))return v.map(r=>campusRoles[String(r) as Role]??String(r)).join('、');if(k==='scopes'&&Array.isArray(v)){const names:Record<string,string>={ALL:'全校',SELF:'本人',COLLEGE:'学院',CLASS:'班级',BUILDING:'楼栋'};return v.map(x=>{const o=x as {type?:string,id?:string};return (names[o.type??'']??o.type??'—')+(o.type==='ALL'||o.type==='SELF'||!o.id?'':' · '+o.id)}).join('、')}if(k==='createdAt'&&typeof v==='number'){const d=new Date(v);if(Number.isFinite(d.valueOf()))return d.toLocaleString('zh-CN',{hour12:false,timeZone:'Asia/Shanghai'})}}return show(v)}
function show(v:unknown):string{if(v===null||v===undefined)return '—';if(typeof v==='boolean')return v?'是':'否';if(typeof v==='object')return Array.isArray(v)?v.map(x=>typeof x==='object'?JSON.stringify(x):String(x)).join('、'):JSON.stringify(v);return String(v)}
function rowId(r:Record<string,unknown>){return String(r.id??r.roomId??(r.room as {id?:string}|undefined)?.id??r.activityId??r.taskId??r.reservationId??'')}
function go(code:string,id:string){void router.push({path:'/p/'+code,query:{id}})}
async function mutate(url:string,body:unknown,method:'POST'|'PUT'='POST',idem=false){if(loading.value)return;loading.value=true;error.value='';notice.value='';try{const payload=JSON.stringify([url,body]);if(idem&&keyPayload.value!==payload){pendingKey.value=crypto.randomUUID();keyPayload.value=payload}await request<unknown>(url,{method,body,idempotencyKey:idem?pendingKey.value:undefined});if(idem){pendingKey.value='';keyPayload.value=''}notice.value='服务端操作成功';await load()}catch(e){error.value=e instanceof Error?e.message:'操作失败';if(e instanceof ApiError&&!['CLIENT_NETWORK_ERROR','CLIENT_TIMEOUT'].includes(e.code)){pendingKey.value='';keyPayload.value=''}}finally{loading.value=false}}
async function publishExam(){if(!examClass.value||!examSpace.value||!examStart.value||!examEnd.value)return;await mutate('/api/admin/exams',{teachingClassId:examClass.value,spaceId:examSpace.value,startsAt:examStart.value,endsAt:examEnd.value})}
async function saveProfile(){await mutate('/api/mobile/me/profile',{phone:phone.value,email:email.value},'PUT')}
async function changePassword(){try{await authApi.changePassword(currentPassword.value,newPassword.value);currentPassword.value='';newPassword.value='';await logoutReal().catch(()=>{});void router.push('/login?real=1')}catch(e){error.value=e instanceof Error?e.message:'改密失败'}}
</script>
<template>
  <section class="paper real-biz" style="padding:clamp(16px,2.5cqw,30px)">
    <div class="heading-line"><div><h1>{{catalog[page]?.title}}</h1></div><button class="secondary" :disabled="loading" @click="load">刷新</button></div>
    <div v-if="page==='A26'" class="real-biz-form"><label>日期<input v-model="date" type="date"></label><button class="secondary" @click="load">查询日历</button></div>
    <div v-if="['M12','A15'].includes(page)" class="real-biz-form"><label>学期编号<input v-model="semester" placeholder="可留空查询全部学期"></label><button class="secondary" @click="load">查询</button></div>
    <form v-if="page==='A15'" class="real-biz-form" @submit.prevent="publishExam"><label>教学班编号<input required v-model="examClass"></label><label>考场编号<input required v-model="examSpace"></label><label>开始时间<input required type="datetime-local" step="300" v-model="examStart"></label><label>结束时间<input required type="datetime-local" step="300" v-model="examEnd"></label><button class="primary" :disabled="loading">发布考试</button></form>
    <div v-if="requiresId.has(page)&&!route.query.id" class="real-biz-form"><label>业务对象编号<input v-model="target" placeholder="从列表选择或输入编号"></label><button class="secondary" @click="load" :disabled="!target">查询详情</button></div>
    <div v-if="page==='M39'" class="real-biz-form"><label>电话<input v-model="phone"></label><label>邮箱<input v-model="email" type="email"></label><button class="primary" :disabled="loading" @click="saveProfile">保存资料</button></div>
    <form v-if="page==='A40'||page==='M40'" class="real-biz-form" @submit.prevent="changePassword"><label>当前密码<input type="password" autocomplete="current-password" v-model="currentPassword" required></label><label>新密码<input type="password" autocomplete="new-password" v-model="newPassword" minlength="8" required></label><button class="primary" type="submit">确认改密</button></form>
    <AdminIdentityAssistant v-if="page==='A03' && realSession?.activeRole==='admin' && realSession.permissions.includes('identity:admin') && realSession.permissions.includes('identity:write')" />
    <ScheduleImportReview v-if="page==='A13' && realSession?.permissions.includes('academic:manage')" @saved="load" />
    <RealAdminActions v-if="page.startsWith('A')" :page="page" :initial-id="idArg" @saved="load"/>
    <p v-if="realSession?.activeRole==='academic' && ['A07','A11','A12','A13','A14'].includes(page)" class="muted">当前教务数据模型尚不支持学院级过滤，管理接口仅允许具有全校授权的账号；普通学院权限不得查看其他学院数据。</p>
    <p v-if="error" class="feedback warn" role="alert">{{error}}</p><p v-if="notice" class="feedback" role="status">{{notice}}</p><p v-if="loading" class="muted">加载中…</p>
    <form v-if="page==='A03'" class="account-filter-form" @submit.prevent="filterAccounts">
      <label>学号 / 工号<input v-model="accountFilters.accountNo" placeholder="按账号查询"></label>
      <label>姓名<input v-model="accountFilters.displayName" placeholder="按姓名查询"></label>
      <label>账号状态<select v-model="accountFilters.enabled"><option value="">全部状态</option><option value="true">启用</option><option value="false">停用</option></select></label>
      <label>角色<select v-model="accountFilters.role"><option value="">全部角色</option><option v-for="(label,key) in campusRoles" :key="key" :value="key">{{label}}</option></select></label>
      <button class="primary" type="submit" :disabled="loading">查询账号</button><button class="secondary" type="button" @click="resetAccountFilters" :disabled="loading">重置</button>
    </form>
    <p v-if="page==='A03'&&!loading" class="table-count">共 {{total}} 条真实账号记录 · 第 {{pageNo}} 页</p>
    <div v-if="records.length" class="real-biz-scroll"><table><thead><tr><th v-for="k in cols" :key="k">{{page==='A03'&&k==='enabled'?'状态':labels[k]??k}}</th><th v-if="hasRowActions">操作</th></tr></thead><tbody><tr v-for="(r,i) in records" :key="i"><td v-for="k in cols" :key="k" :data-col="k"><span v-if="page==='A03'&&k==='enabled'" class="account-state" :class="{enabled:r[k]===true}">{{r[k]===true?'启用':r[k]===false?'停用':'—'}}</span><template v-else>{{displayCell(k,r[k])}}</template></td><td v-if="hasRowActions"><div class="real-biz-actions">
<button v-if="page==='A15'&&r.status==='PUBLISHED'" class="secondary" :disabled="loading" @click="mutate('/api/admin/exams/'+encodeURIComponent(rowId(r))+'/cancel',undefined)">取消考试</button>
      <button v-if="page==='M24'" class="secondary" @click="go('M25',rowId(r))">详情</button>
      <button v-if="page==='M25'&&canCancelReceipt(r.status)" class="secondary" :disabled="loading" @click="mutate('/api/mobile/reservations/'+encodeURIComponent(idArg)+'/cancel',{reason:'用户取消'},'POST',true)">取消预约</button>
      <button v-if="page==='M26'" class="secondary" @click="go('M27',rowId(r))">详情</button>
      <template v-if="page==='M27'"><button class="primary" :disabled="loading" @click="mutate('/api/mobile/activities/'+encodeURIComponent(idArg)+'/signup',undefined,'POST',true)">报名</button><button class="secondary" :disabled="loading" @click="mutate('/api/mobile/activities/'+encodeURIComponent(idArg)+'/signup/cancel',undefined,'POST',true)">取消报名</button></template>
      <button v-if="page==='M13'" class="primary" :disabled="loading||r.canCheckIn===false" @click="mutate('/api/mobile/attendance/tasks/'+encodeURIComponent(String(r.taskId??rowId(r)))+'/check-in',undefined)">签到</button>
      <button v-if="page==='A25'" class="secondary" @click="go('A26',rowId(r))">开放日历</button>
      <template v-if="page==='A28'"><button class="secondary" @click="go('A29',rowId(r))">详情</button><button class="secondary" @click="go('A30',rowId(r))">报名名单</button></template><button v-if="page==='A12'" class="secondary" @click="go('A14',rowId(r))">成绩</button>
    </div></td></tr></tbody></table></div>
    <p v-else-if="!loading&&!error" class="muted">{{path()?'暂无真实记录':'请先选择查询条件或业务对象。'}}</p><div v-if="total>20" class="action-row"><button class="secondary" :disabled="pageNo<=1" @click="pageNo--;load()">上一页</button><span>第 {{pageNo}} 页 · 共 {{total}} 条</span><button class="secondary" :disabled="pageNo*20>=total" @click="pageNo++;load()">下一页</button></div>
  </section>
</template>
<style scoped>.real-biz h1{font-family:"Songti SC","Noto Serif SC",serif;font-size:clamp(24px,3cqw,40px)}.real-biz-form{display:flex;flex-wrap:wrap;align-items:end;gap:12px;margin:18px 0}.real-biz-form label{display:grid;gap:4px;font-size:13px;min-width:100px}.real-biz-form input{width:min(200px,100%)}.real-biz-scroll{overflow:auto;margin-top:18px}.real-biz-scroll table{min-width:560px}.real-biz-scroll td{max-width:300px;overflow-wrap:anywhere;vertical-align:top}.real-biz-actions{display:flex;flex-wrap:wrap;gap:6px}.real-biz-actions button{white-space:nowrap}.real-biz .feedback{margin:12px 0}</style>
