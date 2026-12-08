<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { campusRoles } from '../../platform'
import { assistantFeedback, getReservationSource, latestPublications, livePublications, publicationVersions, savePublication, updateQuestion, visiblePublications, type AssistantFeedback, type Publication } from './model'

const props = defineProps<{ page: string }>()
const route = useRoute()
const router = useRouter()
const kind = computed(() => ['M05','M06','A08','A09'].includes(props.page) ? 'notice' : 'guide')
const label = computed(() => kind.value === 'notice' ? '公告' : '指南')
const query = ref('')
const tab = ref('knowledge')
const selected = computed(() => visiblePublications.value.find(item => item.id === route.query.id && item.kind === kind.value))
const released = computed(() => latestPublications.value.filter(item => item.kind === kind.value))
const publicItems = computed(() => visiblePublications.value.filter(item => item.kind === kind.value && (item.title + item.department).includes(query.value.trim())))
const publishedKnowledge = computed(() => livePublications.value.filter(item => item.kind === 'guide' && item.topic === 'reservation'))
const publicVersions = computed(() => publicationVersions.value.filter(item => item.kind === 'guide').slice().reverse())
const editing = ref<Publication>()
const statuses = { draft: '草稿', published: '已发布', withdrawn: '已撤回' }
function edit(existing?: Publication) {
  editing.value = existing ? { ...existing } : {
    id: crypto.randomUUID(), kind: kind.value, title: '', department: '', body: '', audience: 'all', version: 0, at: '', status: 'draft',
  }
}
watch(() => [props.page, route.query.id], () => {
  editing.value = undefined
  if (props.page === 'A09') edit(released.value.find(item => item.id === route.query.id))
}, { immediate: true })
function save(status: 'draft' | 'published') {
  if (!editing.value) return
  const { title, department, body } = editing.value
  if (![title, department, body].every(value => value.trim())) return
  savePublication({ ...editing.value, title: title.trim(), department: department.trim(), body: body.trim() }, status)
  editing.value = undefined
  if (props.page === 'A09') void router.push('/p/A08')
}
function retest(entry: AssistantFeedback) {
  const source = /场地|预约|教室|投影|审批/.test(entry.question) ? getReservationSource(entry.role ?? 'student') : undefined
  updateQuestion(entry, { retest: source ? '引用 v' + source.version + ' · ' + source.body.split('\n')[1] : '降级 · 无适用已发布条款，转校园服务台。', source: source?.id })
}
const withdrawals = ref('')
function canWithdraw(item: Publication) {
  return publicationVersions.value.filter(record => record.id === item.id && record.status !== 'draft').at(-1)?.status === 'published'
}
function withdraw(item: Publication) {
  const live = publicationVersions.value.filter(record => record.id === item.id && record.status === 'published').at(-1)
  if (live) savePublication(live, 'withdrawn')
  withdrawals.value = ''
}
const large = ref(false)
watch(() => [selected.value?.id, route.query.clause], async ([id, clause]) => {
  if (!id || typeof clause !== 'string' || !/^\d+$/.test(clause)) return
  await nextTick()
  window.requestAnimationFrame(() => document.getElementById('clause-' + clause)?.focus())
}, { immediate: true })
</script>

<template>
<section v-if="page==='A35'">
  <header class="portal-heading"><h1>问答知识与反馈</h1></header>
  <div class="portal-actions" aria-label="知识与反馈筛选">
    <button :aria-pressed="tab==='knowledge'" @click="tab='knowledge'">已发布知识</button>
    <button :aria-pressed="tab==='versions'" @click="tab='versions'">版本</button>
    <button :aria-pressed="tab==='feedback'" @click="tab='feedback'">未解决问题</button>
  </div>
  <div class="portal-panel" v-if="tab==='knowledge'">
    <p v-if="!publishedKnowledge.length">暂无已发布的预约条款。</p>
    <article v-for="item in publishedKnowledge" :key="item.id">
      <h2>{{ item.title }} · v{{ item.version }}</h2><p>{{ item.audience === 'all' ? '全校' : campusRoles[item.audience] }}</p><p>{{ item.body.split('\n')[1] }}</p>
      <RouterLink to="/p/A10">管理发布范围与版本</RouterLink>
    </article>
  </div>
  <ul class="portal-list portal-panel" v-if="tab==='versions'">
    <li v-for="item in publicVersions" :key="item.id + item.version"><strong>{{ item.title }} · v{{ item.version }}</strong><p>{{ statuses[item.status] }} · {{ new Date(item.at).toLocaleString('zh-CN') }} · {{ item.audience === 'all' ? '全校' : campusRoles[item.audience] }}</p><details><summary>查看版本正文</summary><p class="portal-body">{{ item.body }}</p></details></li>
  </ul>
  <div class="portal-panel" v-if="tab==='feedback'">
    <p v-if="!assistantFeedback.some(item => !item.resolved)">暂无未解决问题。</p>
    <ul class="portal-list">
      <li v-for="entry in assistantFeedback.filter(item => !item.resolved)" :key="entry.id">
        <p class="portal-body">{{ entry.question }}</p><p>{{ new Date(entry.at).toLocaleString('zh-CN') }}</p>
        <p v-if="entry.retest" role="status">{{ entry.retest }}</p>
        <div class="portal-actions"><button @click="retest(entry)">用原问题复测</button><button @click="updateQuestion(entry, {resolved: true})">标记已处理</button></div>
      </li>
    </ul>
  </div>
</section>
<section v-else-if="page==='M05' || page==='M07'">
  <header class="portal-heading"><h1>{{ label }}</h1></header>
  <div class="portal-panel">
    <label>搜索{{ label }}<input v-model="query" type="search" placeholder="标题或发布部门"></label>
    <p v-if="!publicItems.length">暂无符合条件的{{ label }}。</p>
    <ul class="portal-list"><li v-for="item in publicItems" :key="item.id">
      <RouterLink :to="{path: page==='M05' ? '/p/M06' : '/p/M08', query:{id:item.id}}">{{ item.title }}</RouterLink>
      <p>{{ item.department }} · {{ new Date(item.at).toLocaleDateString('zh-CN') }}<template v-if="item.kind==='guide'"> · v{{ item.version }}</template></p>
    </li></ul>
  </div>
</section>
<section v-else-if="page==='M06' || page==='M08'">
  <RouterLink :to="kind==='notice' ? '/p/M05' : '/p/M07'">返回{{ label }}列表</RouterLink>
  <header class="portal-heading"><h1>{{ selected?.title ?? label }}</h1></header>
  <article class="portal-panel" v-if="selected">
    <p>{{ selected.department }} · {{ new Date(selected.at).toLocaleString('zh-CN') }} · {{ selected.audience==='all' ? '全校' : campusRoles[selected.audience] }}<template v-if="selected.kind==='guide'"> · 生效版本 v{{ selected.version }}</template></p>
    <button :aria-pressed="large" @click="large=!large">{{ large ? '恢复字号' : '放大正文' }}</button>
    <div class="portal-body" :class="{'portal-large':large}">
      <p v-for="(line, index) in selected.body.split('\n')" :id="'clause-' + (index+1)" tabindex="-1" :class="{'portal-highlight':String(index+1)===route.query.clause}" :key="index">{{ line }}</p>
    </div>
  </article>
  <p v-else role="status">此{{ label }}已撤回、尚未发布或超出当前身份的可见范围。</p>
</section>
<section v-else>
  <header class="portal-heading"><h1>{{ page==='A09' ? '公告编辑' : label + '管理' }}</h1></header>
  <div v-if="editing" class="portal-panel">
    <form class="portal-editor" @submit.prevent="save('published')">
      <label>标题<input v-model.trim="editing.title" required maxlength="80"></label>
      <div class="portal-fields">
        <label>发布部门<input v-model.trim="editing.department" required maxlength="50"></label>
        <label>可见范围<select v-model="editing.audience"><option value="all">全校</option><option v-for="(name, id) in campusRoles" :key="id" :value="id">{{ name }}</option></select></label>
      </div>
      <label v-if="kind==='guide'" class="portal-check"><input v-model="editing.topic" type="checkbox" true-value="reservation" :false-value="undefined">供助手引用预约审批条款（正文第二行）</label>
      <label>正文<textarea v-model="editing.body" required rows="6"></textarea></label>
      <div class="portal-actions"><button class="primary">发布</button><button type="button" :disabled="!editing.title || !editing.department || !editing.body.trim()" @click="save('draft')">保存草稿</button><RouterLink v-if="page==='A09'" to="/p/A08">取消</RouterLink><button v-else type="button" @click="editing=undefined">取消</button></div>
    </form>
  </div>
  <div class="portal-panel" v-if="page!=='A09'">
    <RouterLink v-if="page==='A08'" to="/p/A09">新建公告</RouterLink>
    <button v-else @click="edit()">新建指南</button>
    <ul class="portal-list"><li v-for="item in released" :key="item.id">
      <h2>{{ item.title }}</h2><p>{{ statuses[item.status] }} · v{{ item.version }} · {{ item.department }}</p>
      <div class="portal-actions">
        <RouterLink v-if="page==='A08'" :to="{path:'/p/A09',query:{id:item.id}}">编辑</RouterLink>
        <button v-else @click="edit(item)">编辑</button>
        <button v-if="canWithdraw(item) && withdrawals!==item.id" @click="withdrawals=item.id">撤回</button>
        <template v-if="withdrawals===item.id"><button @click="withdraw(item)">确认撤回</button><button @click="withdrawals=''">取消撤回</button></template>
      </div>
    </li></ul>
  </div>
</section>
</template>
