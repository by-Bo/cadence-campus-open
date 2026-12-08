<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { audit, campusRoles, identity, markRead, messages, notify, type Message, type Role } from '../../platform'
import { stored } from './model'

const props = defineProps<{ page: string }>()
const route = useRoute()
interface Template { id: string; title: string; body: string; audience: Role | 'all' }
interface Delivery { id: string; status: 'failed' | 'sent'; title: string; body: string; audience: Role | 'all'; at: string }
const templates = stored<Template[]>('cadence.portal.messageTemplates', [
  { id: 'MSG-01', title: '现场核销提醒', body: '请按预约凭证上的时段到场，并向值班人员出示凭证。', audience: 'student' },
])
const templateRows = templates.value
const outbox = stored<Delivery[]>('cadence.portal.outbox', [])
const newTemplate = (): Template => ({ id: crypto.randomUUID(), title: '', body: '', audience: 'student' })
const editing = ref<Template>(newTemplate())
const failure = ref(false)
const audienceFilter = ref('')
const deliveryFilter = ref('')
const busy = ref(false)
const message = ref('')
const unreadOnly = ref(false)
const messageType = ref('')
function category(item: Message) {
  if (/^\/(reservation|p\/M2[2-5])/.test(item.path)) return '预约'
  if (/^\/p\/M1[89]/.test(item.path)) return '报修'
  if (/^\/p\/M1[456]/.test(item.path)) return '审批'
  return '通知'
}
const recipients = Object.entries(campusRoles)
const mailbox = computed(() => messages.value.filter(item => item.toRole === 'all' || item.toRole === identity.value.id || item.toRole === identity.value.role))
const inbox = computed(() => mailbox.value.filter(item => (!unreadOnly.value || !item.read) && (!messageType.value || category(item) === messageType.value)))
const selected = computed(() => mailbox.value.find(item => item.id === route.query.id))
watch(() => props.page === 'M36' && selected.value?.id, id => { if (id) markRead(id) }, { immediate: true })
const deliveryPath = (id: string) => '/p/M35?delivery=' + id
const visibleMessages = computed(() => messages.value.filter(item => (!audienceFilter.value || item.toRole === audienceFilter.value) && (!deliveryFilter.value || deliveryFilter.value === (item.read ? 'read' : 'unread'))))
const failedMessages = computed(() => outbox.value.value.filter(item => item.status === 'failed' && (!audienceFilter.value || item.audience === audienceFilter.value)))
function save() {
  if (!editing.value.title.trim() || !editing.value.body.trim()) return
  templates.publish([...templates.read().filter(item => item.id !== editing.value.id), { ...editing.value }])
  audit('保存消息模板', editing.value.title)
  message.value = '已保存模板。'
}
function deliver(item: Delivery) {
  const path = deliveryPath(item.id)
  const roles = item.audience === 'all' ? Object.keys(campusRoles) : [item.audience]
  for (const role of roles) {
    if (!messages.value.some(existing => existing.path === path && existing.toRole === role)) notify(role, item.title, item.body, path)
  }
}
async function send(existing?: Delivery) {
  if (busy.value) return
  const item: Delivery = existing ?? { ...editing.value, id: crypto.randomUUID(), status: 'failed', at: new Date().toISOString() }
  if (!item.title.trim() || !item.body.trim()) return
  busy.value = true
  try {
    await navigator.locks.request('cadence.portal.delivery', () => {
      const records = outbox.read()
      if (records.some(record => record.id === item.id && record.status === 'sent')) return
      outbox.publish([{ ...item, status: 'failed' }, ...records.filter(record => record.id !== item.id)])
      if (failure.value && !existing) {
        message.value = '已模拟投递失败，可在失败记录中补发。'
        audit('消息投递失败', item.title)
        return
      }
      deliver(item)
      outbox.publish([{ ...item, status: 'sent' }, ...records.filter(record => record.id !== item.id)])
      audit(existing ? '补发消息' : '发送消息', item.title)
      message.value = existing ? '已补发。' : '已发送。'
    })
  } catch {
    message.value = '投递暂不可用，请在失败记录重试。'
  } finally { busy.value = false }
}
function download() {
  const cell = (value: string) => '"' + (/^[=+@\-\t\r\n]/.test(value) ? "'" : '') + value.replaceAll('"', '""') + '"'
  const rows = [...visibleMessages.value.map(item => [item.title, item.toRole, item.at, item.read ? '已读' : '未读']), ...(deliveryFilter.value && deliveryFilter.value !== 'failed' ? [] : failedMessages.value.map(item => [item.title, item.audience, item.at, '失败']))]
  const csv = ['标题,范围,时间,状态', ...rows.map(row => row.map(cell).join(','))].join('\r\n')
  const url = URL.createObjectURL(new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = '消息记录.csv'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
</script>

<template>
<section v-if="page==='M35'">
  <header class="portal-heading"><h1>消息</h1></header>
  <div class="portal-panel">
    <div class="portal-fields">
      <label>消息类型<select v-model="messageType"><option value="">全部</option><option>通知</option><option>审批</option><option>预约</option><option>报修</option></select></label>
      <label class="portal-check"><input v-model="unreadOnly" type="checkbox">仅看未读</label>
    </div>
    <p v-if="!inbox.length">暂无{{ unreadOnly ? '未读' : '' }}消息。</p>
    <ul class="portal-list"><li v-for="item in inbox" :key="item.id">
      <RouterLink :to="{path:'/p/M36',query:{id:item.id}}">{{ item.title }}</RouterLink>
      <p>{{ category(item) }} · {{ item.read ? '已读' : '未读' }} · {{ new Date(item.at).toLocaleString('zh-CN') }}</p>
    </li></ul>
  </div>
</section>
<section v-else-if="page==='M36'">
  <RouterLink to="/p/M35">返回消息</RouterLink>
  <header class="portal-heading"><h1>{{ selected?.title ?? '消息详情' }}</h1></header>
  <article v-if="selected" class="portal-panel">
    <p>{{ category(selected) }} · {{ new Date(selected.at).toLocaleString('zh-CN') }}</p><p class="portal-body">{{ selected.body }}</p>
    <RouterLink v-if="selected.path.startsWith('/') && !selected.path.startsWith('//') && !selected.path.startsWith('/p/M35?delivery=')" :to="selected.path">打开关联服务</RouterLink>
  </article>
  <p v-else role="status">当前身份没有此消息。</p>
</section>
<section v-else>
  <header class="portal-heading"><h1>消息管理</h1></header>
  <div class="portal-panel">
    <h2>消息模板与发送范围</h2>
    <div class="portal-actions">
      <button v-for="item in templateRows" type="button" :key="item.id" @click="editing={...item}">{{ item.title }}</button>
      <button type="button" @click="editing=newTemplate()">新建模板</button>
    </div>
    <form class="portal-editor" @submit.prevent="send()">
      <div class="portal-fields">
        <label>标题<input v-model.trim="editing.title" required maxlength="80"></label>
        <label>接收范围<select v-model="editing.audience"><option value="all">全校</option><option v-for="[id, name] in recipients" :key="id" :value="id">{{ name }}</option></select></label>
      </div>
      <label>正文<textarea v-model.trim="editing.body" required rows="3"></textarea></label>
      <label class="portal-check"><input v-model="failure" type="checkbox">模拟本次投递失败</label>
      <div class="portal-actions"><button class="primary" :disabled="busy">发送消息</button><button type="button" :disabled="!editing.title || !editing.body" @click="save">保存模板</button></div>
    </form>
    <p v-if="message" role="status">{{ message }}</p>
  </div>
  <div class="portal-panel">
    <h2>发送记录</h2>
    <div class="portal-fields">
      <label>接收范围<select v-model="audienceFilter"><option value="">所有范围</option><option value="all">全校记录</option><option v-for="[id, name] in recipients" :key="id" :value="id">{{ name }}</option></select></label>
      <label>状态<select v-model="deliveryFilter"><option value="">全部</option><option value="read">已读</option><option value="unread">未读</option><option value="failed">失败</option></select></label>
    </div>
    <button type="button" @click="download">导出筛选结果</button>
    <ul class="portal-list">
      <template v-if="!deliveryFilter || deliveryFilter==='failed'">
        <li v-for="item in failedMessages" :key="item.id"><strong>{{ item.title }}</strong><p>失败 · {{ new Date(item.at).toLocaleString('zh-CN') }}</p><button :disabled="busy" @click="send(item)">补发</button></li>
      </template>
      <li v-for="item in visibleMessages" :key="item.id"><strong>{{ item.title }}</strong><p>{{ campusRoles[item.toRole as Role] ?? item.toRole }} · {{ item.read ? '已读' : '未读' }} · {{ new Date(item.at).toLocaleString('zh-CN') }}</p></li>
    </ul>
  </div>
</section>
</template>
