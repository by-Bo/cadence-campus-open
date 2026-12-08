<script setup lang="ts">
import {computed, ref, watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {identity,campusRoles,notify,audit,signOut} from '../../platform'
import {store,commit,lockAcademic,activate,accountGate,history,newId,overlap,localNow,timeMinutes,visibleClasses,names,className,naturalDates,addDays,changeLeave,leaveStatuses,taskStatus,downloadCsv,type Leave,type LeaveStatus} from './academic'
import TeacherAdmin from './TeacherAdmin.vue'
import {dayLabel, NOW, TODAY} from '../../services/time'
import {rooms} from '../../services/campus'

const props=defineProps<{page:string}>()
const route=useRoute(), router=useRouter()
const titles:Record<string,string>={M02:'找回密码',M09:'我的课表',M10:'课程详情',M11:'我的成绩',M12:'考试安排',M13:'考勤与签到',M14:'请假申请',M15:'我的请假',M16:'请假详情',M17:'我的宿舍',M38:'我的主页',M39:'个人资料',M40:'账号与设置',A18:'请假审批',A19:'请假审批详情',A40:'个人设置'}
const message=ref(''), failed=ref(false), reason=ref(''), pending=ref(false)
const id=computed(()=>String(route.query.id||''))
const account=computed(()=>store.value.accounts.find(a=>a.id===identity.value.id))
const credential=ref({number:'',password:'',newPassword:'',confirm:'',key:'',code:'',application:''})
const profile=ref({phone:'',email:'',messages:true,avatar:''})
const leaveForm=ref({start:'',end:'',reason:'',phone:'',file:undefined as Leave['file']})
const filters=ref({status:'',group:'',date:''})
const notice=ref('')
const week = ref(currentWeek())
const todayColumn = computed(() => {
  const elapsed = Math.floor((Date.parse(TODAY) - Date.parse(store.value.term.start)) / 86400000)
  return ((elapsed % 7) + 7) % 7 + 1
})
const day = ref(todayColumn.value)
const archive = ref(false)
const classes = computed(visibleClasses)
const roomName = (id: string) => rooms.find(room => room.id === id)?.name ?? id
const slotDates = (slot: typeof store.value.slots[number]) => naturalDates(store.value.term, slot.week, slot.weekday)
const datedClasses = computed(() => store.value.slots
  .filter(slot => classes.value.some(item => item.id === slot.classId))
  .flatMap(slot => {
    const period = store.value.term.periods[slot.period - 1]
    return period ? slotDates(slot).map(date => ({ slot, date, period })) : []
  })
  .sort((a, b) => a.date.localeCompare(b.date) || a.period.start.localeCompare(b.period.start)))
const columns = computed(() => Array.from({ length: 7 }, (_, index) => {
  const date = addDays(store.value.term.start, (week.value - 1) * 7 + index)
  return { date, label: dayLabel(date, { weekday: 'short' }), lessons: datedClasses.value.filter(item => item.date === date) }
}))
const nextClass = computed(() => datedClasses.value.find(item => item.date > TODAY || (item.date === TODAY && timeMinutes(item.period.start) > NOW)))
const currentPeriod = (period: {start: string; end: string}) => timeMinutes(period.start) <= NOW && NOW < timeMinutes(period.end)
const courseLink = (slotId: string, date: string) => ({ path: '/p/M10', query: { id: slotId, date } })
const courseSlot=computed(()=>store.value.slots.find(v=>v.id===id.value&&classes.value.some(c=>c.id===v.classId)))
const courseDates = computed(() => {
  const dates = courseSlot.value ? slotDates(courseSlot.value) : []
  const selected = String(route.query.date ?? '')
  return dates.includes(selected) ? [selected] : dates
})
const courseClass=computed(()=>classes.value.find(c=>c.id===(courseSlot.value?.classId||id.value)))
const course=computed(()=>store.value.courses.find(c=>c.id===courseClass.value?.course))
const who=computed(()=>identity.value.id)
const settingsPage=computed(()=>['M39','M40','A40'].includes(props.page))
const placement=computed(()=>store.value.placements.find(p=>p.student===who.value&&!p.end))
const dorm=computed(()=>store.value.dorms.find(d=>d.id===placement.value?.room))
const personal=computed(()=>props.page.startsWith('M'))
const accessibleLeaves=computed(()=>store.value.leaves.filter(l=>personal.value?l.student===who.value:l.approver===who.value||identity.value.role==='admin'))
const leaves=computed(()=>accessibleLeaves.value.filter(l=>(!filters.value.status||l.status===filters.value.status)&&(!filters.value.group||l.group===filters.value.group)&&(!filters.value.date||l.start.slice(0,10)<=filters.value.date&&filters.value.date<=l.end.slice(0,10))))
const leave=computed(()=>accessibleLeaves.value.find(l=>l.id===id.value))
const related=computed(()=>leave.value?store.value.leaves.filter(l=>l.id!==leave.value?.id&&l.student===leave.value?.student&&overlap(l.start,l.end,leave.value!.start,leave.value!.end)):[])
const allowed=(group:string)=>identity.value.role==='admin'||store.value.groups.some(g=>g.id===group&&g.counselor===who.value)
const go=(page:string,record?:string)=>router.push({path:'/p/'+page,query:record?{id:record}:{}})
const warn=(error:unknown)=>{failed.value=true;message.value=error instanceof Error?error.message:String(error)}
async function run(action:()=>void|Promise<void>, success='已保存。') {
 if(pending.value)return
 pending.value=true
 failed.value=false
 message.value=''
 try{await lockAcademic(action);message.value=success}
 catch(error){warn(error)}
 finally{pending.value=false}
}
function currentWeek(){
 const elapsed=Math.floor((Date.parse(TODAY)-Date.parse(store.value.term.start))/604800000)+1
 return Math.min(store.value.term.weeks,Math.max(1,elapsed))
}
watch(()=>[props.page,id.value,who.value],()=>{
 message.value='';failed.value=false;reason.value='';notice.value='';filters.value={status:'',group:'',date:''}
 Object.assign(profile.value,{phone:'',email:'',messages:true,avatar:''},store.value.profiles[who.value])
 week.value=currentWeek()
 if (props.page === 'M09') day.value = todayColumn.value
 if(props.page==='M14'){
  const from=store.value.leaves.find(l=>l.id===id.value&&l.student===who.value&&l.status==='已驳回')
  leaveForm.value={start:from?.start||'',end:from?.end||'',reason:from?.reason||'',phone:from?.phone||profile.value.phone,file:from?.file}
 }
 if(props.page==='A18'){
  void lockAcademic(()=>{
   const expired=accessibleLeaves.value.filter(l=>l.status==='已通过'&&l.end<localNow()&&!l.reminded)
   if(expired.length)commit(next=>next.leaves.forEach(l=>{if(expired.some(v=>v.id===l.id))l.reminded=true}))
   expired.forEach(l=>notify(l.student,'请假已到期','请提交销假申请。','/p/M16?id='+l.id))
  }).catch(warn)
 }
},{immediate:true})
function validateSecret(){
 if(credential.value.newPassword.length<8||credential.value.newPassword!==credential.value.confirm)throw new Error('新密码至少 8 位，两次输入须一致。')
}
function passwordChange(){run(()=>{
 validateSecret()
 commit(s=>{
  const a=s.accounts.find(row=>row.id===who.value)
  if(!a?.enabled||a.password!==credential.value.password)throw new Error('当前密码有误或账号已停用。')
  a.password=credential.value.newPassword;a.forced=false
  credential.value.password='';credential.value.newPassword='';credential.value.confirm=''
 })
 audit('修改密码',who.value)
},'密码已更新。')}
function recover(){run(()=>{
 const v=credential.value
 if(!v.application){
  commit(s=>{
   const a=s.accounts.find(row=>row.number===v.number.trim()&&row.enabled)
   if(!a||v.key.trim().length<2)throw new Error('请核对账号并填写人工核验说明。')
   const existing=s.reset.find(r=>r.account===a.id&&r.status!=='已完成'&&r.expires>Date.now())
   if(existing){v.application=existing.id;return}
   v.application=newId('RESET')
   s.reset.push({id:v.application,account:a.id,key:v.key.trim(),code:String(100000+crypto.getRandomValues(new Uint32Array(1))[0]!%900000),expires:Date.now()+86400000,status:'待核验',attempts:0})
  })
  notify('admin','待核验密码找回',v.application,'/p/A03')
  notice.value='已提交人工核验。请记录申请编号，向管理员领取核验码。'
  return
 }
 validateSecret()
 let invalid=false
 commit(s=>{
  const item=s.reset.find(r=>r.id===v.application.trim()&&s.accounts.some(a=>a.id===r.account&&a.number===v.number.trim()))
  if(!item||item.status!=='已核验'||item.expires<=Date.now()||item.attempts>=5)throw new Error('申请尚未核验、已过期或尝试次数已用尽。')
  if(v.code.trim()!==item.code){item.attempts++;invalid=true;return}
  const a=s.accounts.find(row=>row.id===item.account)
  if(!a?.enabled)throw new Error('此账号已停用。')
  a.password=v.newPassword;a.forced=false;a.revision++;item.status='已完成'
 })
 if(invalid)throw new Error('核验码有误。')
 notice.value='密码已重置，请返回登录。'
},'')}
function profileSave(){run(()=>{
 const v={...profile.value}
 if(v.phone&&!/^\+?[\d ()-]{7,20}$/.test(v.phone))throw new Error('联系方式格式有误。')
 commit(s=>s.profiles[who.value]=v)
 audit('更新个人设置',who.value)
})}
function upload(event:Event,to:'leave'|'avatar'){
 const file=(event.target as HTMLInputElement).files?.[0]
 if(!file)return
 if(file.size>1024*1024||(to==='avatar'&&!/^image\/(png|jpeg|webp|gif)$/.test(file.type))||(to==='leave'&&!/^(image\/(png|jpeg|webp)|application\/pdf)$/.test(file.type))){warn('请上传不超过 1 MB 的 PNG、JPEG 或 WebP 文件。请假附件也可使用 PDF。');return}
 const reader=new FileReader()
 reader.onload=()=>{if(to==='leave')leaveForm.value.file={name:file.name,data:String(reader.result)};else profile.value.avatar=String(reader.result)}
 reader.onerror=()=>warn('附件无法读取。')
 reader.readAsDataURL(file)
}
function submitLeave(){run(async()=>{
 const v={...leaveForm.value}
 if(!v.start||!v.end||v.start>=v.end||!v.reason.trim()||!/^\+?[\d ()-]{7,20}$/.test(v.phone))throw new Error('请核对起止、事由和联系方式。')
 const student=who.value
 const lid=newId('LEAVE')
 let approver=''
 commit(s=>{
  const group=s.groups.find(g=>g.id===account.value?.scope)
  if(!group?.counselor||!s.accounts.some(a=>a.id===group.counselor&&a.enabled&&a.roles.includes('counselor')))throw new Error('班级未配置有效审批人。请联系教务。')
  const conflict=s.leaves.find(l=>l.student===student&&['待审批','已通过','待销假确认'].includes(l.status)&&overlap(l.start,l.end,v.start,v.end))
  if(conflict)throw new Error('已有有效申请与所选时段重叠：'+conflict.start.replace('T',' ')+' 至 '+conflict.end.replace('T',' '))
  approver=group.counselor
  s.leaves.unshift({...v,id:lid,student,group:group.id,approver,status:'待审批',history:[history('待审批','提交申请')]})
 })
 audit('提交请假',lid)
 notify(approver,'请假待审批',v.reason,'/p/A19?id='+lid)
 await go('M16',lid)
})}
function decide(to:LeaveStatus){
 const item=leave.value
 if(item)run(()=>changeLeave(item.id,item.status,to,reason.value))
}
function checkIn(taskId:string){run(()=>{
 commit(s=>{
  const task=s.tasks.find(t=>t.id===taskId)
  if(!task||!s.classes.some(c=>c.id===task.classId&&c.students.includes(who.value)))throw new Error('该签到任务不可用。')
  const now=localNow()
  if(task.closed||now<task.start||now>=task.end)throw new Error('当前不在有效签到时间内。')
  const existing=task.records[who.value]
  if(existing)throw new Error('当前记录为 '+existing.status+'。')
  const status=now>task.lessonStart?'迟到':'已签到'
  if(taskStatus(who.value,task,s)!=='待签到')throw new Error('请假状态需要教师核验。')
  task.records[who.value]={status,history:[history(status)]}
 })
 audit('考勤签到',taskId)
},'签到已记录。')}
function leaveMark(student:string){
 const slot=courseSlot.value
 const period=slot?store.value.term.periods[slot.period-1]:undefined
 if(!slot||!period)return false
 return courseDates.value.some(date=>store.value.leaves.some(l=>l.student===student&&['已通过','待销假确认','已销假'].includes(l.status)&&overlap(l.start,l.end,date+'T'+period.start,date+'T'+period.end)))
}
const fmt=(value:string)=>value.replace('T',' ').slice(0,16)
</script>

<template>
 <section v-if="titles[page]" class="ac-page">
  <header><h1>{{ titles[page] }}</h1></header>
  <p v-if="message" class="ac-status" :class="{error:failed}" :role="failed?'alert':'status'">{{message}}</p>
  <form v-if="page==='M02'" class="ac-card ac-form" @submit.prevent="recover">
   <label>学号或工号<input v-model="credential.number" required autocomplete="username"></label>
   <label v-if="!credential.application">人工核验说明<input v-model="credential.key" placeholder="例如 班级及可供管理人员核对的线索"></label>
   <label>申请编号<input v-model="credential.application" placeholder="已有申请时填写"></label>
   <template v-if="credential.application">
    <label>核验码<input v-model="credential.code" inputmode="numeric" autocomplete="one-time-code"></label>
    <label>新密码<input v-model="credential.newPassword" type="password" autocomplete="new-password"></label>
    <label>确认密码<input v-model="credential.confirm" type="password" autocomplete="new-password"></label>
   </template>
   <p v-if="notice" role="status">{{notice}}</p>
   <div class="ac-actions"><button class="primary">{{credential.application?'重置密码':'提交核验申请'}}</button><RouterLink :to="{ path: route.query.entry==='management'?'/p/A01':'/p/M01', query: { demo:'1', ...(typeof route.query.redirect==='string'?{redirect:route.query.redirect}:{}) } }">返回登录</RouterLink></div>
  </form>
  <template v-else-if="page==='M09'">
   <div class="ac-card ac-actions">
    <label>学期<select v-model="archive"><option :value="false">{{store.term.name}}</option><option :value="true">历史学期</option></select></label>
    <label>教学周<select v-model.number="week" :disabled="archive"><option v-for="n in store.term.weeks" :key="n" :value="n">第 {{n}} 周</option></select></label>
   </div>
   <p v-if="archive" class="ac-card">暂无历史学期课表。</p>
   <template v-else>
    <div class="ac-card ac-scroll ac-desktop timetable-week">
      <table>
        <thead><tr><th scope="col">节次</th><th v-for="column in columns" :key="column.date" scope="col" :class="{ 'timetable-today': column.date === TODAY }">{{ column.label }}<br><small>{{ column.date.slice(5) }}<template v-if="column.date === TODAY"> · 今天</template></small></th></tr></thead>
        <tbody>
          <tr v-for="(period, index) in store.term.periods" :key="index">
            <th scope="row">{{ period.name }}<br><small>{{ period.start }}–{{ period.end }}</small></th>
            <td v-for="column in columns" :key="column.date" :class="{ 'timetable-today': column.date === TODAY, 'timetable-now': column.date === TODAY && currentPeriod(period) }">
              <RouterLink v-for="{slot} in column.lessons.filter(item => item.slot.period === index + 1)" :key="slot.id" :to="courseLink(slot.id, column.date)">
                <strong>{{ className(slot.classId) }}</strong><span>{{ roomName(slot.roomId) }}</span><small>{{ period.start }}–{{ period.end }}</small>
              </RouterLink>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="ac-mobile timetable-mobile">
      <RouterLink v-if="nextClass && week === currentWeek()" class="timetable-next" :to="courseLink(nextClass.slot.id, nextClass.date)">
        <span>下一节 · {{ nextClass.date === TODAY ? '今天' : dayLabel(nextClass.date) }} {{ nextClass.period.start }}</span>
        <strong>{{ className(nextClass.slot.classId) }}</strong>
        <span>{{ roomName(nextClass.slot.roomId) }} · {{ nextClass.period.start }}–{{ nextClass.period.end }}</span>
      </RouterLink>
      <div class="timetable-days" aria-label="选择课表日期">
        <button v-for="(column, index) in columns" :key="column.date" type="button" :aria-pressed="day === index + 1" :aria-label="dayLabel(column.date)" @click="day = index + 1">
          <span>{{ column.date === TODAY ? '今天' : column.label }}</span><strong>{{ column.date.slice(-2) }}</strong>
        </button>
      </div>
      <section v-for="(column, index) in columns" v-show="day === index + 1" :key="column.date" class="ac-card timetable-day">
        <h2>{{ dayLabel(column.date) }}</h2>
        <p v-if="!column.lessons.length" class="muted">这一天没有课程。</p>
        <RouterLink v-for="{slot, period} in column.lessons" :key="slot.id" :to="courseLink(slot.id, column.date)" class="timetable-lesson">
          <time>{{ period.start }}<small>{{ period.end }}</small></time>
          <span><strong>{{ className(slot.classId) }}</strong><small>{{ roomName(slot.roomId) }}</small></span>
          <span v-if="column.date === TODAY && currentPeriod(period)" class="soft-tag">正在上课</span>
        </RouterLink>
      </section>
    </div>
   </template>
  </template>
  <template v-else-if="page==='M10'">
   <div v-if="course&&courseClass" class="ac-card">
    <h2>{{course.name}}</h2><p>{{course.id}} · {{course.credits}} 学分</p><p>{{course.description}}</p><p>任课教师　{{names(courseClass.teacher)}}</p>
    <p v-if="courseSlot">第 {{courseSlot.week}} 周 · {{store.term.periods[courseSlot.period-1]?.name}} · {{roomName(courseSlot.roomId)}} · {{courseDates.join('、')||'停课'}}</p>
    <div v-if="identity.role==='teacher'"><h3>教学班名单</h3><p v-for="student in courseClass.students" :key="student">{{names(student)}} <strong v-if="leaveMark(student)">当节已批准请假</strong></p><RouterLink to="/p/M13">考勤管理</RouterLink></div>
   </div><p v-else class="ac-card">请选择本人相关的课程。</p>
   <RouterLink to="/p/M09">返回课表</RouterLink>
  </template>
  <template v-else-if="page==='M11'">
   <article v-for="g in store.grades.filter(g=>g.published&&g.rows[who])" :key="g.id" class="ac-card">
    <h2>{{className(g.classId)}}</h2><p>总评 <strong>{{g.weights.reduce((sum,w,i)=>sum+(g.rows[who]?.[i]||0)*w.weight/100,0).toFixed(1)}}</strong> · {{store.courses.find(c=>c.id===store.classes.find(v=>v.id===g.classId)?.course)?.credits}} 学分</p>
    <div v-for="(w,i) in g.weights" :key="i" class="ac-score"><span>{{w.name}} · {{w.weight}}%</span><meter :value="g.rows[who]?.[i]||0" min="0" max="100"/><strong>{{g.rows[who]?.[i]}} 分</strong></div>
   </article><p v-if="!store.grades.some(g=>g.published&&g.rows[who])" class="ac-card">暂无已发布成绩。</p>
  </template>
  <template v-else-if="page==='M12'">
   <article v-for="exam in store.exams.filter(exam=>exam.published!==false&&exam.seats.some(s=>s.student===who))" :key="exam.id" class="ac-card"><h2>{{className(exam.classId)}}</h2><p>{{fmt(exam.start)}} – {{fmt(exam.end)}}</p><p>考场 {{exam.roomId}} · 座位 {{exam.seats.find(s=>s.student===who)?.seat}}</p><p>{{exam.note}}</p></article>
   <p v-if="!store.exams.some(exam=>exam.published!==false&&exam.seats.some(s=>s.student===who))" class="ac-card">暂无考试安排。</p>
  </template>
  <template v-else-if="page==='M13'">
   <TeacherAdmin v-if="identity.role==='teacher'" page="A16" embedded/>
   <template v-else>
    <article v-for="task in store.tasks.filter(t=>classes.some(c=>c.id===t.classId))" :key="task.id" class="ac-card"><h2>{{className(task.classId)}}</h2><p>签到窗口 {{fmt(task.start)}} – {{fmt(task.end)}}</p><p>状态　{{task.records[who]?.status||taskStatus(who,task)}}</p><button class="primary" v-if="!task.records[who]&&!task.closed&&localNow()>=task.start&&localNow()<task.end&&taskStatus(who,task)==='待签到'" @click="checkIn(task.id)">签到</button></article>
    <p v-if="!store.tasks.some(t=>classes.some(c=>c.id===t.classId))" class="ac-card">暂无考勤任务。</p>
   </template>
  </template>
  <form v-else-if="page==='M14'" class="ac-card ac-form" @submit.prevent="submitLeave">
   <label>开始时间<input type="datetime-local" v-model="leaveForm.start" required></label>
   <label>结束时间<input type="datetime-local" v-model="leaveForm.end" required></label>
   <label>请假事由<textarea v-model="leaveForm.reason" required maxlength="500" rows="4"></textarea></label>
   <label>联系方式<input type="tel" v-model="leaveForm.phone" required></label>
   <label>请假附件（可选）<input type="file" accept=".jpg,.jpeg,.png,.webp,.pdf" @change="upload($event,'leave')"></label>
   <div class="ac-actions" v-if="leaveForm.file">{{leaveForm.file.name}}<button type="button" class="secondary" @click="leaveForm.file=undefined">移除附件</button></div>
   <label class="ac-check"><input type="checkbox" required>我已核对请假时段和材料</label>
   <button class="primary" :disabled="pending">提交请假</button>
  </form>
  <template v-else-if="page==='M15'||page==='A18'">
   <div class="ac-card ac-actions">
    <label>状态<select v-model="filters.status"><option value="">全部状态</option><option v-for="status in leaveStatuses" :key="status">{{status}}</option></select></label>
    <label v-if="!personal">班级<select v-model="filters.group"><option value="">全部授权班级</option><option v-for="g in store.groups.filter(g=>allowed(g.id))" :key="g.id">{{g.id}}</option></select></label>
    <label v-if="!personal">覆盖日期<input type="date" v-model="filters.date"></label>
    <RouterLink v-if="personal" to="/p/M14" class="primary">申请请假</RouterLink>
    <button v-else class="secondary" @click="downloadCsv('请假审批',[['编号','学生','班级','开始','结束','状态'],...leaves.map(l=>[l.id,names(l.student),l.group,l.start,l.end,l.status])])">导出筛选结果</button>
   </div>
   <p v-if="!leaves.length" class="ac-card">暂无匹配的请假记录。</p>
   <article v-for="l in leaves" :key="l.id" class="ac-card"><div class="ac-actions"><RouterLink :to="'/p/'+(personal?'M16':'A19')+'?id='+l.id"><strong>{{personal?l.reason:names(l.student)+' · '+l.reason}}</strong></RouterLink><span class="ac-pill">{{l.status}}</span></div><p>{{fmt(l.start)}} – {{fmt(l.end)}}</p><p v-if="l.status==='已通过'&&l.end<localNow()">已到期 · 等待学生发起销假</p></article>
  </template>
  <template v-else-if="page==='M16'||page==='A19'">
   <article v-if="leave" class="ac-card">
    <div class="ac-actions"><h2>{{leave.reason}}</h2><span class="ac-pill">{{leave.status}}</span></div>
    <p>{{names(leave.student)}} · {{leave.group}} · {{leave.phone}}</p><p>{{fmt(leave.start)}} – {{fmt(leave.end)}}</p>
    <p v-if="['待审批','待销假确认'].includes(leave.status)">当前办理人　{{names(leave.approver)}}</p>
    <p v-if="leave.status==='已通过'">当前办理人　{{names(leave.student)}}</p>
    <a v-if="leave.file" :href="leave.file.data" :download="leave.file.name">下载 {{leave.file.name}}</a>
    <p v-if="related.length">重叠申请 {{related.map(l=>l.id+' · '+fmt(l.start)+' 至 '+fmt(l.end)).join('；')}}</p>
    <ol class="ac-timeline"><li v-for="(h,i) in leave.history" :key="i"><strong>{{h.status}}</strong><p>{{h.actor}} · {{new Date(h.at).toLocaleString('zh-CN',{timeZone:'Asia/Shanghai'})}}</p><p v-if="h.reason">{{h.reason}}</p></li></ol>
    <div class="ac-actions" v-if="personal">
     <button v-if="leave.status==='待审批'" class="secondary" @click="decide('已撤回')">撤回请假</button>
     <button v-if="leave.status==='已通过'" class="primary" @click="decide('待销假确认')">申请销假</button>
     <RouterLink v-if="leave.status==='已驳回'" :to="'/p/M14?id='+leave.id">重新申请</RouterLink>
    </div>
    <div v-else-if="leave.status==='待审批'||leave.status==='待销假确认'" class="ac-form"><label>审批意见<textarea v-model="reason" rows="2"></textarea></label><div class="ac-actions"><button class="primary" v-if="leave.status==='待销假确认'" @click="decide('已销假')">确认销假</button><template v-else><button class="primary" @click="decide('已通过')">批准请假</button><button class="secondary" @click="decide('已驳回')">驳回请假</button></template></div></div>
   </article>
   <p v-else class="ac-card">请选择你有权查看的请假记录。</p>
   <RouterLink :to="'/p/'+(personal?'M15':'A18')">返回请假列表</RouterLink>
  </template>
  <template v-else-if="page==='M17'">
   <article v-if="dorm&&placement" class="ac-card"><h2>{{dorm.label}} · {{placement.bed}} 床</h2><p>入住日期 {{placement.start}} · 责任部门 宿舍管理办公室</p><p>请保管好钥匙，遵守宿舍消防和用电规定。</p><RouterLink :to="{path:'/p/M18',query:{location:dorm.label}}">在此地点发起报修</RouterLink></article><p v-else class="ac-card">暂无在住宿舍。</p>
  </template>
  <template v-else-if="page==='M38'">
   <article class="ac-card"><img v-if="store.profiles[who]?.avatar" class="ac-avatar" :src="store.profiles[who]?.avatar" alt="个人头像"><h2>{{identity.name}}</h2><p>{{campusRoles[identity.role]}} · {{identity.scope}}</p><div class="ac-actions" v-if="account&&account.roles.length>1"><button class="secondary" v-for="role in account.roles.filter(r=>r!==identity.role)" :key="role" @click="run(()=>{if(account)activate(account,role)},'身份已切换。')">切换为{{campusRoles[role]}}</button></div></article>
   <div class="ac-card ac-actions"><RouterLink v-for="[code,label] in (identity.role==='student'?[['M39','个人资料'],['M40','账号与设置'],['M15','我的请假'],['M19','我的报修'],['M24','我的预约'],['M28','我的活动'],['M32','我的失物'],['M34','我的反馈']]:[['M39','个人资料'],['M40','账号与设置'],['A02','岗位工作台']])" :key="code" :to="'/p/'+code">{{label}}</RouterLink></div>
  </template>
  <template v-else-if="settingsPage">
   <form v-if="page!=='M39'||!accountGate()" class="ac-card ac-form" @submit.prevent="profileSave">
    <h2>个人资料</h2><p>{{identity.name}} · {{account?.number}} · {{identity.scope}}</p>
    <template v-if="page!=='M40'"><img class="ac-avatar" v-if="profile.avatar" :src="profile.avatar" alt="个人头像"><label>上传头像<input type="file" accept="image/png,image/jpeg,image/webp,image/gif" @change="upload($event,'avatar')"></label><label>联系方式<input type="tel" v-model="profile.phone"></label><label>电子邮箱<input type="email" v-model="profile.email"></label></template>
    <label v-if="page!=='M39'" class="ac-check"><input type="checkbox" v-model="profile.messages">接收非事务通知</label>
    <button class="primary">保存资料与偏好</button>
   </form>
   <form v-if="page!=='M39'" class="ac-card ac-form" @submit.prevent="passwordChange">
    <h2>修改密码</h2><p v-if="accountGate()==='password'" role="alert">首次登录或管理员要求重新设置密码。完成后即可访问其他功能。</p>
    <label>当前密码<input type="password" autocomplete="current-password" required v-model="credential.password"></label>
    <label>新密码<input type="password" autocomplete="new-password" minlength="8" required v-model="credential.newPassword"></label>
    <label>确认密码<input type="password" autocomplete="new-password" required v-model="credential.confirm"></label>
    <button class="primary">保存密码</button>
   </form>
   <div v-if="page!=='M39'" class="ac-card ac-actions"><RouterLink to="/p/M07">服务说明</RouterLink><button class="secondary" @click="signOut();go(['student','teacher'].includes(identity.role)?'M01':'A01')">退出登录</button></div>
  </template>
 </section>
 <TeacherAdmin v-else :page="page"/>
</template>

<style>
.ac-page{display:grid;gap:16px;min-width:0}.ac-page h1{margin:8px 0;font-size:clamp(26px,5cqw,38px)}.ac-page h2{margin:0 0 5px;font-size:1.2rem}.ac-card{border:1px solid #d9e3e5;border-radius:14px;background:#fff;padding:clamp(14px,2cqw,23px);margin:0;color:#162b3d}.ac-card p{margin:8px 0}.ac-form{display:grid;gap:14px;justify-items:start}.ac-form label{display:grid;gap:6px;width:min(100%,480px)}.ac-page input:not([type=checkbox]),.ac-page select,.ac-page textarea{border:1px solid #acbec4;border-radius:7px;padding:8px 11px;min-width:0;max-width:100%;color:inherit;background:#fff;font:inherit}.ac-page textarea{resize:vertical;width:100%}.ac-form .ac-check{display:flex;align-items:center;gap:8px}.ac-actions{display:flex;flex-wrap:wrap;align-items:center;gap:11px}.ac-page button{min-height:36px}.ac-page a:focus-visible,.ac-page button:focus-visible,.ac-page input:focus-visible,.ac-page select:focus-visible,.ac-page textarea:focus-visible{outline:3px solid #2f7874;outline-offset:2px}.ac-status{margin:0;border-radius:8px;background:#e4f3ec;color:#145648;padding:10px 14px}.ac-status.error{color:#7a2621;background:#faeae6}.ac-pill{border:1px solid #a7bbc1;border-radius:99px;background:#edf4f6;padding:3px 9px;font-size:.85rem}.ac-scroll{overflow:auto}.ac-page table{border-collapse:collapse;width:100%;text-align:left}.ac-page td,.ac-page th{vertical-align:top;padding:8px;border-bottom:1px solid #d9e3e5}.ac-page td a{display:block}.ac-mobile{display:none}.ac-score{display:grid;grid-template-columns:minmax(100px,1fr) 2fr auto;align-items:center;gap:10px}.ac-score meter{width:100%}.ac-timeline{margin-left:12px;padding-left:20px;border-left:2px solid #a5bbc2;list-style:disc}.ac-timeline li{padding:6px 0}.ac-avatar{width:64px;height:64px;object-fit:cover;border-radius:50%}.ac-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,230px),1fr));gap:14px}.ac-page a.primary{display:inline-flex;align-items:center;text-decoration:none}
@container campus-shell (max-width:640px){.ac-mobile{display:block}.ac-desktop{display:none}}
</style>
