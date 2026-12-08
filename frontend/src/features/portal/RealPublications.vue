<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { campusRoles, type Role } from '../../platform'
import { portalApi, type GuideInput, type NoticeInput, type PortalGuide, type PortalNotice } from '../../services/apiContracts'

const props = defineProps<{ page: string }>()
const route = useRoute()
const router = useRouter()
const admin = computed(() => props.page.startsWith('A'))
const noticeKind = computed(() => ['M05','M06','A08','A09'].includes(props.page))
const detail = computed(() => ['M06','M08','A09'].includes(props.page))
const label = computed(() => noticeKind.value ? '公告' : '指南')
const notices = ref<PortalNotice[]>([])
const guides = ref<PortalGuide[]>([])
const selectedNotice = ref<PortalNotice>()
const selectedGuide = ref<PortalGuide>()
const query = ref('')
const pagination = ref(1)
const size = 20
const total = ref(0)
const failure = ref('')
const status = ref('')
const loading = ref(false)
const changing = ref(false)
const large = ref(false)
const editing = ref<{ id?: string; guideCode: string; title: string; body: string; role: string; scopeType: string; scopeId: string; startsAt: string; endsAt: string }>()
const liveStatus = (value: string) => ({ DRAFT: '草稿', PUBLISHED: '已发布', WITHDRAWN: '已撤回' }[value] ?? value)
const currentId = computed(() => typeof route.query.id === 'string' ? route.query.id : '')
const scopes = ['ALL','COLLEGE','CLASS','BUILDING','SPACE','SELF']
let generation = 0

function fromRoles(roles: string) { return roles === '*' ? '*' : roles.split(',').filter(Boolean).join(',') }
function startEdit(existing?: PortalNotice | PortalGuide) {
  editing.value = {
    id: existing?.id,
    guideCode: existing && 'guideCode' in existing ? existing.guideCode : '',
    title: existing?.title ?? '',
    body: existing ? ('body' in existing ? existing.body : existing.content) : '',
    role: existing ? fromRoles(existing.visibleRoles) : '*',
    scopeType: existing?.scopeType ?? 'ALL',
    scopeId: existing?.scopeId ?? '*',
    startsAt: existing && 'effectiveFrom' in existing ? (existing.effectiveFrom ?? '').slice(0,16) : '',
    endsAt: existing && 'effectiveTo' in existing ? (existing.effectiveTo ?? '').slice(0,16) : '',
  }
}
async function reload() {
  const id = ++generation
  failure.value = ''; loading.value = true; selectedNotice.value = undefined; selectedGuide.value = undefined
  notices.value = []; guides.value = []; total.value = 0
  try {
    if (detail.value) {
      if (!currentId.value && props.page === 'A09') { if (!editing.value) startEdit(); return }
      if (!currentId.value) { failure.value = '未指定记录编号'; return }
      if (noticeKind.value) {
        const data = await portalApi.notice(currentId.value, admin.value)
        if (id !== generation) return
        selectedNotice.value = data
        if (props.page === 'A09') {
          if (data.status === 'DRAFT') startEdit(data)
          else failure.value = '只允许编辑草稿；已发布记录应按状态办理。'
        }
      } else {
        const data = await portalApi.guide(currentId.value, admin.value)
        if (id !== generation) return
        selectedGuide.value = data
        await nextTick()
        const anchor = typeof route.query.anchor === 'string' ? route.query.anchor : ''
        if (/^section-\d+$/.test(anchor)) document.getElementById(anchor)?.scrollIntoView({ block:'center' })
      }
    } else if (noticeKind.value) {
      const data = await portalApi.notices({page: pagination.value, size}, query.value.trim() || undefined, admin.value)
      if (id !== generation) return
      notices.value = data.items; total.value = data.total
    } else {
      const data = await portalApi.guides({ page: pagination.value, size }, query.value.trim() || undefined, admin.value)
      if (id !== generation) return
      guides.value = data.items; total.value = data.total
    }
  } catch (e) { if (generation === id) failure.value = e instanceof Error ? e.message : '加载失败' }
  finally { if (generation === id) loading.value = false }
}
watch(() => [props.page, route.query.id, route.query.anchor], () => {
  editing.value = undefined; pagination.value = 1; query.value = ''; status.value = ''; void reload()
}, { immediate: true })
function search() { pagination.value = 1; void reload() }
function turnPage(n: number) { pagination.value += n; void reload() }
const chunks = computed(() => {
  const result: string[] = []
  for (const line of (selectedGuide.value?.content ?? '').split(/\n\s*\n|\n/)) {
    const text = line.trim()
    for(let i=0; i<text.length; i+=600) result.push(text.slice(i,i+600))
  }
  return result
})
async function mutate(action: () => Promise<void>, message: string) {
  if(changing.value) return
  changing.value = true; failure.value = ''; status.value = ''
  try { await action(); status.value = message }
  catch(e) { failure.value = e instanceof Error ? e.message : '操作失败' }
  finally { changing.value = false }
}
async function readNotice() {
  if(!selectedNotice.value || selectedNotice.value.read) return
  const id = selectedNotice.value.id
  await mutate(async () => { await portalApi.markRead(id); await reload() }, '已读状态已保存')
}
async function save() {
  const edit = editing.value
  if(!edit) return
  const roles = edit.role.trim() === '*' ? ['*' as const] : edit.role.split(',').map(x=>x.trim()).filter(Boolean) as Role[]
  if (!roles.length || roles.some(r => r !== '*' && !Object.keys(campusRoles).includes(r))) { failure.value = '请检查角色范围（* 或已定义的角色代码）'; return }
  const audience = {visibleRoles: roles, scopeType: edit.scopeType, scopeId: edit.scopeType==='ALL' ? '*' : edit.scopeId.trim()}
  if(!audience.scopeId){failure.value='请填写受众范围 ID';return}
  await mutate(async () => {
    if(noticeKind.value) {
      const input: NoticeInput = {title:edit.title, body:edit.body, audience}
      if(edit.id) await portalApi.editNotice(edit.id,input)
      else await portalApi.createNotice(input)
      editing.value = undefined
      await router.push('/p/A08')
    } else {
      const input: GuideInput = {guideCode:edit.guideCode,title:edit.title,content:edit.body,audience,effectiveFrom:edit.startsAt || null,effectiveTo:edit.endsAt || null}
      if(edit.id) await portalApi.newGuideVersion(edit.id,input)
      else await portalApi.createGuide(input)
      editing.value=undefined; await reload()
    }
  }, '服务端草稿已保存')
}
const confirming = ref('')
const recordKey = (item: PortalNotice | PortalGuide) => 'versionId' in item ? item.versionId : item.id
async function updateStatus(item: PortalNotice | PortalGuide, action: 'publish' | 'withdraw') {
  if(action==='withdraw' && confirming.value!==recordKey(item)){confirming.value=recordKey(item);return}
  confirming.value=''
  await mutate(async () => {
    if('versionId' in item) await portalApi.setGuideStatus(item.versionId,action)
    else await portalApi.setNoticeStatus(item.id,action)
    await reload()
  }, action==='publish'?'已发布':'已撤回')
}
</script>

<template>
<section>
  <RouterLink v-if="page==='M06'" to="/p/M05">返回公告列表</RouterLink>
  <RouterLink v-if="page==='M08'" to="/p/M07">返回指南列表</RouterLink>
  <RouterLink v-if="page==='A09'" to="/p/A08">返回公告管理</RouterLink>
  <header class="portal-heading"><h1>{{ page==='A09'?'公告编辑':selectedNotice?.title ?? selectedGuide?.title ?? (admin ? label + '管理' : noticeKind ? '通知公告' : '办事指南') }}</h1></header>
  <p v-if="loading" class="portal-panel" role="status">加载中…</p>
  <p v-if="failure" class="portal-panel" role="alert">{{ failure }}<button :disabled="loading || changing" type="button" @click="reload">重试查询</button></p>
  <p v-if="status" role="status">{{ status }}</p>

  <article v-if="page==='M06' && selectedNotice" class="portal-panel">
    <p>{{ selectedNotice.publishedAt?.slice(0, 10) ?? '' }} · {{ selectedNotice.read ? '已读' : '未读' }}</p>
    <p class="portal-body">{{ selectedNotice.body }}</p>
    <button type="button" :disabled="changing || !!selectedNotice.read" @click="readNotice">{{ selectedNotice.read ? '已读' : '确认已读' }}</button>
  </article>
  <article v-else-if="page==='M08' && selectedGuide" class="portal-panel">
    <p>生效版本 v{{selectedGuide.versionNo}}</p>
    <p>生效时间：{{ selectedGuide.effectiveFrom?.slice(0, 10) ?? '发布后生效' }} 至 {{ selectedGuide.effectiveTo?.slice(0, 10) ?? '持续有效' }}</p>
    <button type="button" :aria-pressed="large" @click="large=!large">{{large?'恢复字号':'放大正文'}}</button>
    <div class="portal-body" :class="{'portal-large':large}">
      <p v-for="(chunk,i) in chunks" :key="i" :id="'section-'+(i+1)" :class="{'portal-highlight': route.query.anchor==='section-'+(i+1)}">{{chunk}}</p>
    </div>
  </article>

  <aside v-if="admin && editing" class="portal-panel">
    <h2>{{ editing.id ? (noticeKind ? '编辑草稿' : '创建新版本') : '新建草稿' }}</h2>
    <form class="portal-editor" @submit.prevent="save">
      <label v-if="!noticeKind">指南编码<input v-model.trim="editing.guideCode" required maxlength="64" :readonly="!!editing.id"></label>
      <label>标题<input v-model.trim="editing.title" required maxlength="255" :readonly="!noticeKind && !!editing.id"></label>
      <label>可见角色（* 或逗号分隔角色代码）<input v-model="editing.role" required></label>
      <small>角色：{{Object.keys(campusRoles).join('、')}}</small>
      <div class="portal-fields">
        <label>受众范围<select v-model="editing.scopeType"><option v-for="scope in scopes" :key="scope">{{scope}}</option></select></label>
        <label v-if="editing.scopeType!=='ALL'">范围 ID<input v-model.trim="editing.scopeId" required maxlength="64"></label>
      </div>
      <div v-if="!noticeKind" class="portal-fields">
        <label>生效开始<input type="datetime-local" v-model="editing.startsAt"></label>
        <label>生效结束<input type="datetime-local" v-model="editing.endsAt"></label>
      </div>
      <label>正文<textarea v-model="editing.body" required rows="7" :maxlength="noticeKind ? 20000 : 50000"></textarea></label>
      <div class="portal-actions">
        <button class="primary" :disabled="changing">保存草稿</button>
        <button v-if="page!=='A09'" type="button" :disabled="changing" @click="editing=undefined">取消</button>
      </div>
      <small>草稿保存后需在列表单独发布；不使用本机演示数据。</small>
    </form>
  </aside>

  <article v-if="!detail" class="portal-panel">
    <div class="portal-actions" v-if="admin">
      <RouterLink v-if="page==='A08'" to="/p/A09">新建公告</RouterLink>
      <button v-else type="button" @click="startEdit()">新建指南</button>
    </div>
    <form class="portal-actions" @submit.prevent="search">
      <label class="portal-grow">搜索{{label}}<input v-model="query" type="search" placeholder="标题或正文"></label>
      <button class="primary" :disabled="loading">搜索</button>
    </form>
    <ul class="portal-list" v-if="noticeKind">
      <li v-for="item in notices" :key="item.id">
        <RouterLink v-if="!admin" :to="{path:'/p/M06',query:{id:item.id}}">{{item.title}}</RouterLink>
        <h2 v-else>{{item.title}}</h2>
        <p>{{item.publishedAt ?? ''}} · {{admin ? liveStatus(item.status) : item.read ? '已读':'未读'}}</p>
        <div v-if="admin" class="portal-actions">
          <RouterLink v-if="item.status==='DRAFT'" :to="{path:'/p/A09',query:{id:item.id}}">编辑草稿</RouterLink>
          <button v-if="item.status==='DRAFT'" type="button" :disabled="changing" @click="updateStatus(item,'publish')">发布</button>
          <button v-if="item.status==='PUBLISHED'" type="button" :disabled="changing" @click="updateStatus(item,'withdraw')">{{confirming===recordKey(item)?'确认撤回':'撤回'}}</button>
        </div>
      </li>
    </ul>
    <ul class="portal-list" v-else>
      <li v-for="item in guides" :key="item.versionId">
        <RouterLink v-if="!admin" :to="{path:'/p/M08',query:{id:item.versionId}}">{{item.title}} · v{{item.versionNo}}</RouterLink>
        <h2 v-else>{{item.title}} · v{{item.versionNo}}</h2>
        <p>{{admin ? liveStatus(item.status) : '生效版本'}} · {{item.effectiveFrom ?? ''}}</p>
        <div v-if="admin" class="portal-actions">
          <button type="button" :disabled="changing" @click="startEdit(item)">新建版本</button>
          <button v-if="item.status==='DRAFT'" type="button" :disabled="changing" @click="updateStatus(item,'publish')">发布</button>
          <button v-if="item.status==='PUBLISHED'" type="button" :disabled="changing" @click="updateStatus(item,'withdraw')">{{confirming===recordKey(item)?'确认撤回':'撤回'}}</button>
        </div>
      </li>
    </ul>
    <p v-if="!loading && !failure && total===0">暂无符合条件的{{label}}。</p>
    <div v-if="total" class="portal-actions">
      <button :disabled="pagination===1 || loading" type="button" @click="turnPage(-1)">上一页</button>
      <span>第 {{pagination}} 页 / 共 {{Math.ceil(total/size)}} 页</span>
      <button :disabled="pagination*size>=total || loading" type="button" @click="turnPage(1)">下一页</button>
    </div>
  </article>
</section>
</template>
