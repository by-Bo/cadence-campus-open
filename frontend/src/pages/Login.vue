<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight, ChevronDown, ChevronRight, Eye, EyeOff, GraduationCap, LockKeyhole, Mic, Monitor, Send, ShieldCheck, Smartphone, UserRound, X } from 'lucide-vue-next'
import { audit, campusRoles, clientMode, identity, setClientMode, signedIn, type Role } from '../platform'
import { activate, commit, lockAcademic, newId, pageAccess, store, type Account } from '../features/academic/academic'
import { defaultAccess, landing } from './access'
import { NOW, clock } from '../services/time'
import { authApi, type SessionResponse } from '../services/apiContracts'
import { hasAccessToken, clearAccessToken, request } from '../services/api'
import { acceptRealSession, logoutReal, realSession, enterDemoMode } from '../services/realSession'
import { welcomeRegistrationIntent } from './welcomeRegistration'

type Entry = 'people' | 'management'
const props = defineProps<{ page: 'M01' | 'A01' }>()
const router = useRouter()
const route = useRoute()
const campusPhoto = import.meta.env.BASE_URL + 'images/ecut-login-campus.webp'
// Official ECUT emblem downloaded from the university's published identity page.
const schoolEmblem = import.meta.env.BASE_URL + 'images/ecut-official-emblem.png'
const mascot = import.meta.env.BASE_URL + 'images/cadence-login-assistant.jpg'
const campusTime = clock(NOW)
const campusPeriod = computed(() => store.value.term.periods.find(period => campusTime >= period.start && campusTime < period.end)?.name ?? '校园时光')
const loginMode = ref<'demo' | 'real'>(route.query.demo === '1' && route.query.real !== '1' ? 'demo' : 'real')
const realCandidate = ref<SessionResponse>()
const forcePassword = ref(false)
const newPassword = ref('')
const loginNotice = ref('')
const entry = ref<Entry>(props.page === 'A01' ? 'management' : 'people')
const number = ref('')
const password = ref('')
const revealPassword = ref(false)
const pending = ref(false)
const error = ref('')
const verifiedRoles = ref<Role[]>([])
const selectedRole = ref<Role>()
const roleSelect = ref<HTMLSelectElement>()
const demoDetails = ref<HTMLDetailsElement>()
const submitButton = ref<HTMLButtonElement>()
const loginPassword = ref<HTMLInputElement>()
const registrationDialog = ref<HTMLDialogElement>()
const registrationName = ref('')
const registrationAccount = ref('')
const registrationPassword = ref('')
const registrationConfirmation = ref('')
const registrationError = ref('')
const registering = ref(false)
const registrationFromAssistant = ref(false)

function belongsToEntry(role: Role) {
  const isAcademicUser = role === 'student' || role === 'teacher'
  return entry.value === 'people' ? isAcademicUser : !isAcademicUser
}

const demoAccounts = computed(() => store.value.accounts.filter(account =>
  account.enabled && account.id.endsWith('-01') && account.roles.some(belongsToEntry)
))
const recoveryLink = computed(() => ({
  path: '/p/M02',
  query: { entry: entry.value, ...(loginMode.value==='real'?{real:'1'}:{demo:'1'}), ...(typeof route.query.redirect === 'string' ? { redirect: route.query.redirect } : {}) },
}))

watch([number, password, entry], () => {
  error.value = ''
  verifiedRoles.value = []
  selectedRole.value = undefined
})

function useDemoAccount(account: Account) {
  loginMode.value = 'demo'
  number.value = account.number
  password.value = 'Campus123'
  revealPassword.value = false
  if (demoDetails.value) demoDetails.value.open = false
  void nextTick(() => submitButton.value?.focus())
}

function destination(role: Role, forced: boolean) {
  const fallback = landing(role)
  if (forced) return fallback.startsWith('/p/A') ? '/p/A40' : '/p/M40'
  const redirect = route.query.redirect
  if (typeof redirect !== 'string' || !redirect.startsWith('/') || redirect.startsWith('//') || redirect === '/') return fallback
  const target = router.resolve(redirect)
  const code = String(target.meta.code ?? '')
  if (!code || ['M01', 'A01', 'M02', 'denied'].includes(code)) return fallback
  return (pageAccess(code, role) ?? defaultAccess(code, role)) ? target.fullPath : fallback
}

async function selectLoginMode(mode: 'demo' | 'real') {
  if (pending.value) return
  if (mode === 'demo' && hasAccessToken()) { try { await logoutReal() } catch { clearAccessToken() } }
  if (mode === 'demo') enterDemoMode()
  loginMode.value = mode; realCandidate.value = undefined; forcePassword.value = false
  number.value = ''; password.value = ''; newPassword.value = ''; error.value = ''; loginNotice.value = ''
}
async function loginServer() {
  if (pending.value) return
  pending.value = true; error.value = ''; loginNotice.value = ''
  try {
    if (forcePassword.value) {
      await authApi.changePassword(password.value, newPassword.value)
      clearAccessToken(); realCandidate.value = undefined; forcePassword.value = false
      password.value = ''; newPassword.value = ''; loginNotice.value = '密码已更新，请使用新密码重新登录。'; return
    }
    let session: SessionResponse
    if (realCandidate.value && selectedRole.value) {
      session = await authApi.switchRole(selectedRole.value)
    } else {
      if (hasAccessToken()) { try { await logoutReal() } catch { clearAccessToken() } }
      session = await authApi.login({ accountNo: number.value.trim(), password: password.value })
      const allowed = session.roles.filter(belongsToEntry)
      if (!allowed.length) { await logoutReal(); throw new Error('当前账号不属于所选的身份入口') }
      if (session.mustChangePassword) { realCandidate.value = session; forcePassword.value = true; return }
      if (allowed.length > 1) { realCandidate.value = session; verifiedRoles.value = allowed; await nextTick(); roleSelect.value?.focus(); return }
      if (session.activeRole !== allowed[0]) session = await authApi.switchRole(allowed[0]!)
    }
    if (!belongsToEntry(session.activeRole)) { await logoutReal(); throw new Error('服务端身份与入口不一致') }
    acceptRealSession(session); realCandidate.value = undefined; password.value = ''; verifiedRoles.value = []
    await router.replace(landing(session.activeRole))
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '真实认证暂不可用'; if (!forcePassword.value) { realCandidate.value = undefined; clearAccessToken() } }
  finally { pending.value = false }
}
async function login() {
  if (loginMode.value === 'real') { await loginServer(); return }
  if (pending.value) return
  pending.value = true
  error.value = ''
  try {
    if (hasAccessToken()) { try { await logoutReal() } catch { clearAccessToken() } }
    enterDemoMode()
    const result = await lockAcademic(() => {
      const account = store.value.accounts.find(item => item.number === number.value.trim())
      if (!account || account.password !== password.value) throw new Error('学号、工号或密码有误，请核对后重试。')
      if (!account.enabled) throw new Error('账号已停用，请联系校园管理人员。')
      const roles = account.roles.filter(belongsToEntry)
      if (!roles.length) throw new Error('此账号不属于当前身份入口，请切换师生端或管理端。')
      if (roles.length > 1 && !selectedRole.value) return { kind: 'choose' as const, roles }
      const role = selectedRole.value ?? roles[0]!
      if (!roles.includes(role)) throw new Error('当前身份已变化，请重新选择。')
      activate(account, role)
      audit('统一登录', account.number)
      return { kind: 'success' as const, role, forced: account.forced }
    })
    if (result.kind === 'choose') {
      verifiedRoles.value = result.roles
      pending.value = false
      await nextTick()
      roleSelect.value?.focus()
      return
    }
    password.value = ''
    await router.replace(destination(result.role, result.forced))
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '登录暂不可用，请稍后重试。'
  } finally {
    pending.value = false
  }
}

type ChatMessage = { speaker: 'assistant' | 'user'; text: string }
const assistantDialog = ref<HTMLDialogElement>()
const assistantTrigger = ref<HTMLButtonElement>()
const assistantInput = ref<HTMLInputElement>()
const chatScroll = ref<HTMLElement>()
const chatText = ref('')
const assistantThinking = ref(false)
const chatMessages = ref<ChatMessage[]>([])
const awaitingRegistrationChoice = ref(false)
const listening = ref(false)
const assistantError = ref('')
const initialGreeting = computed(() => loginMode.value === 'real'
  ? '你好！需要注册学生账号，还是遇到了登录问题？'
  : '你好！需要创建演示账号，还是想了解怎么登录？')
watch(loginMode, () => {
  chatMessages.value = []
  awaitingRegistrationChoice.value = false
})

// Browser speech recognition is optional. It is only started by an explicit user click.
type VoiceRecognition = {
  lang: string; continuous: boolean; interimResults: boolean
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null
  onerror: (() => void) | null; onend: (() => void) | null
  start: () => void; abort: () => void
}
const speechWindow = window as Window & { SpeechRecognition?: new () => VoiceRecognition; webkitSpeechRecognition?: new () => VoiceRecognition }
const SpeechRecognition = speechWindow.SpeechRecognition ?? speechWindow.webkitSpeechRecognition
let recognition: VoiceRecognition | undefined

function scrollChat() {
  void nextTick(() => { if (chatScroll.value) chatScroll.value.scrollTop = chatScroll.value.scrollHeight })
}
function addMessage(speaker: ChatMessage['speaker'], text: string) {
  chatMessages.value.push({ speaker, text })
  scrollChat()
}
function openAssistant() {
  if (demoDetails.value) demoDetails.value.open = false
  if (!chatMessages.value.length) chatMessages.value = [{ speaker: 'assistant', text: initialGreeting.value }]
  if (!assistantDialog.value?.open) assistantDialog.value?.showModal()
  void nextTick(() => assistantInput.value?.focus())
}
function stopVoice() {
  recognition?.abort()
  recognition = undefined
  listening.value = false
}
function closeAssistant() {
  stopVoice()
  assistantDialog.value?.close()
}
function onAssistantClose() {
  stopVoice()
  if (!registrationDialog.value?.open) void nextTick(() => assistantTrigger.value?.focus())
}
function startVoice() {
  if (!SpeechRecognition || listening.value) return
  assistantError.value = ''
  try {
    recognition = new SpeechRecognition()
    recognition.lang = 'zh-CN'
    recognition.continuous = false
    recognition.interimResults = false
    recognition.onresult = e => {
      const transcript = e.results[0]?.[0]?.transcript?.trim()
      if (transcript) { chatText.value = transcript; sendChat() }
    }
    recognition.onerror = () => { listening.value = false; assistantError.value = '语音识别不可用，请直接输入文字。' }
    recognition.onend = () => { listening.value = false; recognition = undefined }
    listening.value = true
    recognition.start()
  } catch {
    listening.value = false
    assistantError.value = '无法启动语音识别，请使用文字输入。'
  }
}
async function sendChat(value = chatText.value) {
  const text = value.trim().slice(0, 200)
  if (!text || assistantThinking.value) return
  chatText.value = ''
  assistantError.value = ''
  addMessage('user', text)
  const intent = welcomeRegistrationIntent(text, awaitingRegistrationChoice.value)
  const kind = loginMode.value === 'real' ? '学生' : '演示'
  awaitingRegistrationChoice.value = intent === 'clarify'
  if (/^(?:我)?(?:想|要|想要|帮我)?(?:找回|忘记)密码(?:了|怎么办|怎么弄)?[。？?！!]?$/.test(text.replace(/\s/g, ''))) {
    closeAssistant()
    await router.push(recoveryLink.value)
    return
  }
  switch (intent) {
    case 'open':
      addMessage('assistant', `我已打开${kind}账号注册表单。提交成功后就能用新账号登录。`)
      openRegistration()
      return
    case 'clarify':
      addMessage('assistant', `你想现在注册一个${kind}账号吗？`)
      return
    case 'decline':
      addMessage('assistant', '好。需要登录帮助时，告诉我你遇到了什么问题。')
      return
    case 'staff':
      addMessage('assistant', '教师与管理账号由校园管理员开通。已有账号的话，可以直接选择对应入口登录。')
      return
    case 'trouble':
      addMessage('assistant', '注册时遇到了什么提示？如果用户名已被占用，可以换一个用户名再提交。')
      return
  }
  // Keep public FAQ requests limited to a fixed topic.
  const reset = /找回|忘记.{0,4}密码|修改密码|重置密码/.test(text)
  const topic = reset ? 'RESET' : /登录|登陆/.test(text) ? 'LOGIN' : /演示|体验/.test(text) ? 'DEMO' : /功能|服务|预约|报修|课表/.test(text) ? 'SERVICES' : /你好|您好|早上好|下午好|晚上好/.test(text) ? 'GREETING' : 'HELP'
  const fallback = reset ? '请在登录页选择“找回密码”，按提示完成身份核验。' : '我可以帮你注册学生账号，也可以解答登录和校园服务问题。'
  assistantThinking.value = true
  try {
    const answer = await request<{text:string;mode:string}>('/api/auth/welcome-chat',{method:'POST',body:{topic},anonymous:true,timeoutMs:15000})
    addMessage('assistant', answer.text + (answer.mode==='DEEPSEEK'?'':'（本地引导）'))
  } catch {
    addMessage('assistant', fallback + '（本地引导）')
  } finally { assistantThinking.value = false }
}
function saveDemoAccount(name: string) {
  const displayName = name.trim().slice(0, 20) || '演示同学'
  return lockAcademic(() => {
    let generatedNumber = newId('DEMO')
    while (store.value.accounts.some(a => a.number === generatedNumber)) generatedNumber = newId('DEMO')
    const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'
    const secret = 'Cc!2' + Array.from(crypto.getRandomValues(new Uint8Array(12)), n => alphabet.charAt(n % alphabet.length)).join('')
    const account: Account = { id: newId('ACC'), number: generatedNumber, name: displayName, roles: ['student'], scope: '本地演示（未分班）', enabled: true, password: secret, forced: false, revision: 0 }
    commit(next => {
      if (next.accounts.some(a => a.number === account.number || a.id === account.id)) throw new Error('账号编号冲突，请重试。')
      next.accounts.push(account)
    })
    return account
  })
}
function openRegistration() {
  if (!registrationDialog.value || registrationDialog.value.open) return
  if (demoDetails.value) demoDetails.value.open = false
  registrationFromAssistant.value = assistantDialog.value?.open === true
  if (registrationFromAssistant.value) closeAssistant()
  registrationName.value = ''
  registrationAccount.value = ''
  registrationPassword.value = ''
  registrationConfirmation.value = ''
  registrationError.value = ''
  registrationDialog.value.showModal()
}
async function registerAccount() {
  if (registering.value) return
  registrationError.value = ''
  if (loginMode.value === 'real' && registrationPassword.value !== registrationConfirmation.value) {
    registrationError.value = '两次输入的密码不一致。'
    return
  }
  registering.value = true
  try {
    if (loginMode.value === 'real') {
      const accountNo = registrationAccount.value.trim().toLowerCase()
      await authApi.register({
        accountNo,
        displayName: registrationName.value.trim(),
        password: registrationPassword.value,
      })
      number.value = accountNo
      password.value = ''
      loginNotice.value = '账号已注册，请输入刚设置的密码登录。'
    } else {
      const account = await saveDemoAccount(registrationName.value)
      number.value = account.number
      password.value = account.password
      loginNotice.value = '演示账号已注册，账号和密码已填写。点击登录即可进入。'
    }
    entry.value = 'people'
    revealPassword.value = false
    registrationFromAssistant.value = false
    registrationDialog.value?.close()
    await nextTick()
    if (loginMode.value === 'real') loginPassword.value?.focus()
    else submitButton.value?.focus()
  } catch (failure) {
    registrationError.value = failure instanceof Error ? failure.message : '注册失败，请重试。'
  } finally {
    registering.value = false
  }
}
function onRegistrationClose() {
  registrationPassword.value = ''
  registrationConfirmation.value = ''
  if (registrationFromAssistant.value) {
    registrationFromAssistant.value = false
    openAssistant()
  }
}
onUnmounted(stopVoice)
</script>

<template>
  <section class="login-gateway" aria-label="节律校园统一登录">
    <div class="login-scene" aria-hidden="true">
      <img class="login-campus-image" :src="campusPhoto" alt="" fetchpriority="high">
    </div>
    <header class="login-topbar">
      <div class="login-brand" aria-label="节律校园">
        <img class="login-school-emblem" :src="schoolEmblem" alt="节律校园标识" width="73" height="79">
        <div class="login-school-name"><strong>节律校园</strong><small>CADENCE CAMPUS</small></div>
        <span class="login-brand-divider" aria-hidden="true"></span>
        <div class="login-product-name"><strong>节律校园</strong><small>CADENCE CAMPUS</small></div>
      </div>
      <div class="login-device-switch" role="group" aria-label="选择使用端">
        <button type="button" :aria-pressed="clientMode==='web'" :disabled="pending" @click="setClientMode('web')"><Monitor :size="18" aria-hidden="true"/>网页端</button>
        <button type="button" :aria-pressed="clientMode==='mobile'" :disabled="pending" @click="setClientMode('mobile')"><Smartphone :size="17" aria-hidden="true"/>手机端</button>
      </div>
    </header>

    <div class="login-body">
      <div class="login-campus-caption">
        <h2>节律校园</h2>
        <div class="login-campus-description">智慧校园综合服务平台</div>
        <p>CADENCE CAMPUS</p>
        <span class="login-caption-accent" aria-hidden="true"></span>
      </div>
      <div class="login-panel">
        <header class="login-heading">
          <span class="login-eyebrow"><i></i>统一身份认证</span>
          <h1>欢迎登录</h1>
          <p>使用校园账号，进入你的专属工作台。</p>
        </header>
        <form class="login-form" @submit.prevent="login">
          <fieldset :disabled="pending" class="login-form-fields">
            <div class="login-auth-mode" role="group" aria-label="认证方式">
              <button type="button" :aria-pressed="loginMode==='demo'" @click="selectLoginMode('demo')">本地演示</button>
              <button type="button" :aria-pressed="loginMode==='real'" @click="selectLoginMode('real')">真实接口登录</button>
            </div>
            <div class="login-entry-switch" role="group" aria-label="选择身份入口">
              <button type="button" :aria-pressed="entry==='people'" @click="entry='people'"><GraduationCap :size="22" aria-hidden="true"/>师生端</button>
              <button type="button" :aria-pressed="entry==='management'" @click="entry='management'"><ShieldCheck :size="21" aria-hidden="true"/>管理端</button>
            </div>
            <div class="login-credential">
              <label for="login-number">账号</label>
              <div class="login-input-wrap">
                <UserRound :size="19" aria-hidden="true"/>
                <input id="login-number" v-model="number" name="username" autocomplete="username" autocapitalize="off" spellcheck="false" placeholder="用户名、学号或工号" required>
              </div>
            </div>
            <div class="login-credential">
              <label for="login-password">密码</label>
              <div class="login-input-wrap">
                <LockKeyhole :size="19" aria-hidden="true"/>
                <input id="login-password" ref="loginPassword" v-model="password" name="password" autocomplete="current-password" :type="revealPassword?'text':'password'" placeholder="请输入密码" required>
                <button type="button" class="login-password-toggle" :aria-label="revealPassword?'隐藏密码':'显示密码'" @click="revealPassword=!revealPassword"><EyeOff v-if="revealPassword" :size="19" aria-hidden="true"/><Eye v-else :size="19" aria-hidden="true"/></button>
              </div>
            </div>
            <div v-if="verifiedRoles.length" class="login-credential">
              <label for="login-role">选择已授权身份</label>
              <select id="login-role" ref="roleSelect" v-model="selectedRole" required>
                <option :value="undefined" disabled>请选择本次登录身份</option>
                <option v-for="role in verifiedRoles" :key="role" :value="role">{{ campusRoles[role] }}</option>
              </select>
            </div>
            <div v-if="forcePassword" class="login-credential"><label for="real-new-password">首次登录：设置新密码（至少8位）</label><div class="login-input-wrap"><LockKeyhole :size="19"/><input id="real-new-password" v-model="newPassword" type="password" autocomplete="new-password" minlength="8" required></div></div>
            <p v-if="loginNotice" class="login-notice" role="status">{{ loginNotice }}</p>
            <p v-if="error" class="login-error" role="alert">{{ error }}</p>
            <div class="login-recovery">
              <button v-if="loginMode==='demo'" type="button" aria-haspopup="dialog" @click="openRegistration">注册演示账号</button>
              <button v-else-if="entry==='people' && !forcePassword && !verifiedRoles.length" type="button" aria-haspopup="dialog" @click="openRegistration">注册账号</button>
              <RouterLink :to="recoveryLink" :aria-disabled="pending" @click="pending && $event.preventDefault()">找回密码</RouterLink>
            </div>
          </fieldset>
          <button ref="submitButton" class="login-submit" type="submit" :disabled="pending">{{ pending?'处理中…':forcePassword?'更新密码':verifiedRoles.length?'进入工作台':'登录' }}<ArrowRight :size="22" aria-hidden="true"/></button>
        </form>
        <details v-if="loginMode==='demo'" ref="demoDetails" class="login-demo">
          <summary><span>本地演示账号</span><ChevronDown :size="16" aria-hidden="true"/></summary>
          <div class="login-demo-popover">
            <p>课程设计演示，选择账号可自动填写初始密码 Campus123。</p>
            <div class="login-demo-list">
              <button v-for="account in demoAccounts" :key="account.id" type="button" :disabled="pending" @click="useDemoAccount(account)">
                <span>{{ account.number }}</span><small>{{ account.roles.filter(belongsToEntry).map(role=>campusRoles[role]).join('、') }}</small>
              </button>
            </div>
          </div>
        </details>
        <button v-if="(loginMode==='demo' || entry==='people') && !forcePassword && !verifiedRoles.length" ref="assistantTrigger" type="button" class="login-assistant" aria-haspopup="dialog" :disabled="pending" @click="openAssistant">
          <img class="login-mascot" :src="mascot" alt="节律校园橘猫助手" width="82" height="82">
          <span class="login-assistant-copy"><strong>节律 AI 迎宾顾问 <i aria-hidden="true"></i></strong><small>下午好，有什么可以帮您？</small></span>
          <ChevronRight :size="22" aria-hidden="true"/>
        </button>
        <RouterLink v-if="loginMode==='real'?!!realSession:signedIn" class="login-return" :to="landing(loginMode==='real'&&realSession?realSession.activeRole:identity.role)">返回当前工作台</RouterLink>
      </div>
    </div>
    <footer class="login-footer">
      <span class="login-footer-lockup">CADENCE CAMPUS <span aria-hidden="true">·</span> 统一身份认证 <span aria-hidden="true">·</span> {{ loginMode==='real'?'真实认证':'本地演示' }}</span>
      <span class="login-footer-status"><span><i aria-hidden="true"></i>{{ loginMode==='real'?'真实接口认证':'本地演示模式' }}</span><span class="login-footer-time">{{ campusPeriod }} · {{ campusTime }}</span></span>
    </footer>

    <dialog ref="registrationDialog" class="assistant-dialog" aria-labelledby="login-registration-title" @cancel="registering && $event.preventDefault()" @close="onRegistrationClose">
      <form class="assistant-confirm login-registration" @submit.prevent="registerAccount">
        <h2 id="login-registration-title">{{ loginMode==='real' ? '注册学生账号' : '注册演示账号' }}</h2>
        <p>{{ loginMode==='real' ? '注册后可使用用户名登录校园平台。教师和管理账号由管理员开通。' : '创建一个普通学生账号，仅在当前浏览器的本地演示中使用。' }}</p>
        <fieldset class="login-registration-fields" :disabled="registering">
          <template v-if="loginMode==='real'">
            <label for="login-registration-account">用户名</label>
            <input id="login-registration-account" v-model="registrationAccount" name="username" autocomplete="username" autocapitalize="off" spellcheck="false" maxlength="32" pattern="[a-zA-Z][a-zA-Z0-9_\-]{3,31}" placeholder="4–32 位，字母开头，可含数字、下划线或连字符" required>
          </template>
          <label for="login-registration-name">{{ loginMode==='real' ? '姓名或昵称' : '昵称（可选）' }}</label>
          <input id="login-registration-name" v-model="registrationName" :maxlength="loginMode==='real' ? 40 : 20" placeholder="请输入姓名或昵称" autocomplete="nickname" :required="loginMode==='real'">
          <template v-if="loginMode==='real'">
            <label for="login-registration-password">密码</label>
            <input id="login-registration-password" v-model="registrationPassword" name="new-password" type="password" autocomplete="new-password" minlength="8" maxlength="128" placeholder="至少 8 位" required>
            <label for="login-registration-confirmation">确认密码</label>
            <input id="login-registration-confirmation" v-model="registrationConfirmation" type="password" autocomplete="new-password" minlength="8" maxlength="128" required>
          </template>
        </fieldset>
        <p v-if="registrationError" class="login-error" role="alert">{{ registrationError }}</p>
        <div class="assistant-actions">
          <button type="button" class="assistant-secondary" :disabled="registering" @click="registrationDialog?.close()">取消</button>
          <button type="submit" class="assistant-primary" :disabled="registering">{{ registering ? '正在注册…' : '注册' }}</button>
        </div>
      </form>
    </dialog>

    <dialog ref="assistantDialog" class="assistant-dialog" aria-labelledby="login-assistant-title" @close="onAssistantClose" @click.self="closeAssistant">
      <div class="assistant-card">
        <header class="assistant-head">
          <img :src="mascot" alt="" width="52" height="52">
          <div><h2 id="login-assistant-title">节律 AI 迎宾顾问</h2><p>校园登录与账号注册</p></div>
          <button type="button" class="assistant-icon-btn" aria-label="关闭迎宾顾问" @click="closeAssistant"><X :size="21"/></button>
        </header>
        <div ref="chatScroll" class="assistant-messages" role="log" aria-live="polite" aria-label="对话记录">
          <div v-for="(message, index) in chatMessages" :key="index" class="assistant-message" :class="message.speaker">
            <img v-if="message.speaker==='assistant'" :src="mascot" alt="" width="32" height="32">
            <p>{{ message.text }}</p>
          </div>
          <p v-if="assistantThinking" class="assistant-disclaimer" role="status">迎宾顾问正在思考…</p>
          <p v-if="assistantError" class="login-error" role="alert">{{ assistantError }}</p>
        </div>
        <div class="assistant-suggestions"><button type="button" @click="sendChat('注册账号')">注册账号 <ArrowRight :size="14"/></button><button type="button" @click="sendChat('找回密码')">忘记密码</button></div>
        <form class="assistant-compose" @submit.prevent="sendChat()">
          <input ref="assistantInput" v-model="chatText" aria-label="给迎宾顾问发消息" placeholder="例如：注册账号" maxlength="200" autocomplete="off">
          <button v-if="SpeechRecognition" type="button" class="assistant-icon-btn" :aria-label="listening?'停止语音识别':'语音输入（由浏览器识别）'" :aria-pressed="listening" @click="listening?stopVoice():startVoice()"><Mic :size="19"/></button>
          <button class="assistant-send" type="submit" aria-label="发送消息" :disabled="!chatText.trim() || assistantThinking"><Send :size="18"/></button>
        </form>
        <p class="assistant-disclaimer">请在注册表单中填写密码<span v-if="SpeechRecognition"> · 语音由浏览器识别</span></p>
      </div>
    </dialog>
  </section>
</template>

<style scoped>
/* All new layout and visual tokens are local to the existing unified-login component. */
:global(.login-main:has(> .login-gateway)) { padding: 0; display: block; min-width: 0; }
.login-gateway {
  --login-ink: #0c2a50;
  --login-primary: #073668;
  --login-serif: "Songti SC", "Noto Serif CJK SC", "Noto Serif SC", "SimSun", serif;
  position: relative; isolation: isolate; width: 100%; min-height: 100dvh;
  display: grid; grid-template-rows: auto 1fr auto; overflow: hidden;
  color: var(--login-ink); background: linear-gradient(130deg,#f8f6ee 0%,#dfeffd 52%,#cde6fb 100%);
  font-variant-numeric: tabular-nums;
}
.login-scene { position: absolute; inset: 0; z-index: -2; pointer-events: none; overflow: hidden; }
.login-campus-image {
  display: block; width: 76%; height: 100%; object-fit: cover; object-position: 51% 50%;
  filter: saturate(1.16) contrast(1.06) brightness(1.025); 
  mask-image: linear-gradient(90deg,#000 0%,#000 68%,#000e 76%,transparent 100%);
}
.login-scene::after {
  content: ''; position: absolute; inset: 0;
  background: linear-gradient(180deg,#e8f4ffbf 0%,#e7f4ff3d 15%,transparent 26%,transparent 54%,#102c4280 82%,#173b5c33 100%),
    linear-gradient(90deg,transparent 47%,#e3f1fa22 58%,#e5f3fe8f 71%,#d8edffdf 100%);
  mask-image: linear-gradient(90deg,#000 0%,#000 60%,transparent 99%);
}
.login-topbar {
  display: flex; align-items: center; justify-content: space-between; gap: 24px;
  padding: clamp(18px,2.6cqw,42px) clamp(24px,5.4cqw,90px) 0;
  min-width: 0;
}
.login-brand { display: flex; align-items: center; gap: clamp(10px,1.6cqw,24px); min-width: 0; text-shadow: 0 1px 7px #f3f9ffb3; }
.login-school-emblem { display: block; flex: none; width: clamp(47px,4.5cqw,77px); height: auto; object-fit: contain; filter: drop-shadow(0 2px 2px #dff0ff80); }
.login-school-name,.login-product-name { display: grid; min-width: 0; gap: 3px; }
.login-brand strong { font-family: var(--login-serif); font-size: clamp(21px,2.25cqw,37px); font-weight: 800; letter-spacing: .04em; line-height: 1.12; color: #0b315c; white-space: nowrap; }
.login-brand small { font-size: clamp(8px,.69cqw,11px); font-weight: 650; line-height: 1.35; color: #14385d; letter-spacing: .055em; }
.login-product-name small { letter-spacing: .19em; }
.login-brand-divider { width: 1px; height: 45px; flex: none; background: #193d6478; }
.login-device-switch { display: flex; align-items: center; gap: 9px; flex: none; }
.login-device-switch button { min-height: 36px; display: flex; align-items: center; justify-content: center; gap: 7px; color: var(--login-ink); background: #eaf6ff3d; border: 1px solid transparent; border-radius: 100px; padding: 6px 13px; font-size: 13px; font-weight: 650; white-space: nowrap; }
.login-device-switch button[aria-pressed=true] { border-color: #143b66; background: #ffffff32; }
.login-device-switch button:hover { background: #ffffff8c; }
.login-body { display: grid; grid-template-columns: minmax(0,1.51fr) minmax(360px,1fr); align-items: center; gap: clamp(24px,3cqw,55px); padding: clamp(20px,2cqw,34px) clamp(24px,3.3cqw,56px) clamp(26px,3cqw,48px) clamp(24px,5.4cqw,90px); min-width: 0; }
.login-campus-caption { align-self: end; padding-bottom: clamp(8px,1.4cqw,21px); min-width: 0; color: #fff; text-shadow: 0 2px 11px #092745a6; animation: login-enter .6s cubic-bezier(.16,1,.3,1) both; }
.login-campus-caption h2 { font-family: var(--login-serif); font-size: clamp(36px,4.25cqw,72px); letter-spacing: .018em; font-weight: 800; line-height: 1.16; margin: 0 0 4px; }
.login-campus-description { font-family: var(--login-serif); font-size: clamp(18px,1.8cqw,28px); letter-spacing: .10em; color: #fffdf4; font-weight: 650; }
.login-campus-caption p { font-size: clamp(9px,.95cqw,15px); color: #f3f7ff; letter-spacing: .16em; margin-top: 8px; overflow-wrap: anywhere; }
.login-caption-accent { display: block; width: clamp(42px,4cqw,70px); height: 4px; border-radius: 5px; margin-top: 13px; background: #f4b44f; }
.login-panel {
  width: 100%; max-width: 640px; justify-self: end; min-width: 0; position: relative;
  padding: clamp(24px,2.9cqw,46px) clamp(24px,3.1cqw,50px) clamp(20px,2.2cqw,34px);
  border-radius: clamp(19px,1.65cqw,28px); border: 1px solid #ffffffd9;
  background: linear-gradient(145deg,#f9fcffdb 0%,#eaf5ffdc 50%,#dceeffed 100%);
  box-shadow: inset 0 0 0 1px #a9d0f275,0 18px 46px -24px #32639366;
  backdrop-filter: blur(19px) saturate(125%); -webkit-backdrop-filter: blur(19px) saturate(125%);
  animation: login-enter .68s .06s cubic-bezier(.16,1,.3,1) both;
}
.login-heading { margin-bottom: clamp(11px,1.6cqw,23px); }
.login-eyebrow { display: flex; align-items: center; gap: 9px; color: #1a3659; font-size: 13px; font-weight: 700; letter-spacing: .06em; }
.login-eyebrow i { display: inline-block; width: 23px; height: 5px; border-radius: 5px; background: #eda72d; }
.login-heading h1 { font-family: var(--login-serif); font-size: clamp(39px,3.8cqw,64px); font-weight: 800; letter-spacing: .025em; line-height: 1.1; color: #0a2b54; margin: 10px 0 7px; }
.login-heading p { color: #365575; font-size: clamp(13px,1.12cqw,17px); line-height: 1.6; }
.login-auth-mode { display:flex; justify-content:flex-end; gap: 4px; }
.login-auth-mode button { border:0; border-radius:5px; padding:3px 8px; font-size:11px; background:transparent; color:#3b5d82; }
.login-auth-mode button[aria-pressed=true] { background:#e2effd; color:#123b66; font-weight:700; }
.login-notice { font-size:13px; color:#286f50; }
.login-form-fields { display: grid; gap: clamp(11px,1.06cqw,17px); }
.login-entry-switch { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 3px; padding: 3px; border: 1px solid #8cafd1; border-radius: 11px; background: #e2effc60; }
.login-entry-switch button { min-height: 42px; display: flex; align-items: center; justify-content: center; gap: 9px; border-radius: 8px; border: 0; padding: 7px 9px; color: #113b67; background: transparent; font-weight: 650; font-size: clamp(14px,1.2cqw,18px); }
.login-entry-switch button[aria-pressed=true] { background: var(--login-primary); color: #fff; box-shadow: 0 2px 5px #09366826; }
.login-entry-switch button:not([aria-pressed=true]):hover { background: #eff7ff; }
.login-credential { display: grid; gap: 5px; }
.login-credential label { font-size: 13px; color: #123154; font-weight: 700; }
.login-input-wrap { display: flex; align-items: center; gap: 10px; padding: 0 13px; min-height: clamp(44px,3.2cqw,53px); border-radius: 10px; border: 1px solid #a3bdd7; background: #f8fcff69; box-shadow: inset 0 1px 1px #fff7; }
.login-input-wrap > svg { flex: none; color: #264e78; }
.login-input-wrap input:not([type=checkbox],[type=radio]) { min-width: 0; width: 100%; padding: 10px 0; min-height: 40px; color: #0d315a; font-size: 14px; border: 0; border-radius: 0; background: transparent; box-shadow: none; outline: none; }
.login-input-wrap input::placeholder { color: #59738f; opacity: 1; }
.login-input-wrap:focus-within { border-color: #245e9b; box-shadow: 0 0 0 3px #77aee936; }
.login-input-wrap input:focus-visible { outline: none; }
.login-input-wrap input:-webkit-autofill { -webkit-box-shadow: 0 0 0 1000px #eef6ff inset; -webkit-text-fill-color: #0d315a; }
.login-password-toggle { display: grid; place-items: center; flex: none; width: 34px; min-height: 34px; border: 0; border-radius: 6px; padding: 3px; background: transparent; color: #28517c; }
.login-password-toggle:hover { background: #d9eaff; }
.login-credential select { width: 100%; border-color: #a3bdd7; border-radius: 10px; background: #f8fcff; }
.login-recovery { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 6px 12px; }
.login-recovery a,.login-recovery button { font-size: 13px; font-weight: 650; color: #234e80; text-decoration: none; }
.login-recovery button { padding: 0; border: 0; background: none; }
.login-recovery :is(a,button):hover { text-decoration: underline; }
.assistant-confirm.login-registration { margin: 0; padding: 24px; border: 0; }
.login-registration h2 { margin: 0; font-size: 22px; }
.login-registration-fields { display: grid; gap: 6px; min-width: 0; margin: 0; padding: 0; border: 0; }
.login-registration-fields label:not(:first-child) { margin-top: 3px; }
.assistant-dialog:has(.login-registration) { overflow: auto; }
.login-error { color: #8c302b; background: #fcebe8; border: 1px solid #edc9c2; padding: 9px 11px; border-radius: 8px; font-size: 13px; }
.login-submit { display: flex; justify-content: center; align-items: center; gap: 13px; width: 100%; min-height: clamp(48px,3.8cqw,61px); margin-top: 14px; border: 1px solid #123c68; border-radius: 11px; color: #fff; background: var(--login-primary); font-size: clamp(17px,1.55cqw,23px); letter-spacing: .1em; font-weight: 700; box-shadow: 0 8px 13px -9px #123b6891; }
.login-submit:hover:not(:disabled) { background: #11487d; }
.login-submit svg { transition: transform .2s; }
.login-submit:hover:not(:disabled) svg { transform: translateX(3px); }
.login-demo { margin-top: 8px; position: relative; }
.login-demo summary { display: flex; justify-content: center; align-items: center; gap: 9px; padding: 7px 0; color: #214871; font-weight: 600; list-style: none; font-size: 13px; }
.login-demo summary::-webkit-details-marker { display: none; }
.login-demo[open] summary svg { transform: rotate(180deg); }
.login-demo-popover { position: absolute; bottom: calc(100% + 3px); left: 0; right: 0; z-index: 4; border: 1px solid #b8cce4; border-radius: 12px; background: #f8fcff; padding: 13px; box-shadow: 0 12px 25px #1849752b; }
.login-demo-popover p { color: #476680; font-size: 12px; margin-bottom: 10px; }
.login-demo-list { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); gap: 6px; max-height: 230px; overflow: auto; }
.login-demo-list button { min-width: 0; display: grid; gap: 2px; padding: 7px 9px; text-align: left; color: #254e7a; background: #edf5ff; border: 1px solid #dae7f5; border-radius: 7px; font-size: 13px; }
.login-demo-list button span,.login-demo-list button small { overflow-wrap: anywhere; }
.login-demo-list button small { font-size: 11px; color: #536f8f; }
.login-demo-list button:hover { background: #e2efff; }
.login-assistant { display: flex; align-items: center; gap: clamp(9px,1cqw,15px); width: 100%; min-width: 0; min-height: 76px; padding: 8px 14px 8px 10px; margin-top: 10px; border-radius: 17px; border: 1px solid #b9d5ed; background: linear-gradient(133deg,#fff9,#e3f3ffb3); color: #183b63; text-align: left; }
.login-mascot { display: block; flex: none; width: clamp(51px,5.1cqw,85px); height: auto; aspect-ratio: 1; object-fit: contain; border-radius: 50%; border: 1px solid #f9fdff; box-shadow: 0 3px 8px #34739d1a; }
.login-assistant-copy { display: grid; flex: 1; min-width: 0; gap: 3px; }
.login-assistant-copy strong { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; font-size: clamp(14px,1.28cqw,19px); font-weight: 750; line-height: 1.3; }
.login-assistant-copy strong i { width: 8px; height: 8px; flex: none; background: #2aab7a; border-radius: 50%; }
.login-assistant-copy small { color: #466783; font-size: clamp(11px,.95cqw,14px); line-height: 1.5; }
.login-assistant > svg { flex: none; }
.login-assistant:hover { background: #f6fbff; border-color: #7fafd9; box-shadow: 0 4px 12px #2f679018; }
.login-return { display: block; text-align: center; font-size: 12px; margin-top: 8px; text-decoration: none; }
.login-footer { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 8px 20px; min-height: 48px; padding: 12px clamp(24px,3.3cqw,56px); background: #eaf4ffbc; border-top: 1px solid #ffffffca; color: #15375c; font-size: clamp(10px,.82cqw,13px); font-weight: 600; letter-spacing: .025em; }
.login-footer-lockup { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.login-footer-status { display: flex; align-items: center; gap: 14px; white-space: nowrap; }
.login-footer-status > span:first-child { display: flex; align-items: center; gap: 7px; }
.login-footer-status i { width: 7px; height: 7px; border-radius: 50%; background: #279b73; }
.login-footer-time { padding-left: 14px; border-left: 1px solid #7998b6; }
.login-panel button,.login-input-wrap { transition: background-color .18s,border-color .18s,box-shadow .18s; }
@keyframes login-enter { from { opacity: 0; transform: translateY(9px); } to { opacity: 1; transform: translateY(0); } }

/* Native modal: accessible keyboard focus, viewport-constrained mobile layout. */
.assistant-dialog { width: min(510px,calc(100cqw - 28px),calc(100% - 28px)); max-height: min(770px,calc(100dvh - 32px)); padding: 0; border: 1px solid #b7cee5; border-radius: 22px; color: var(--login-ink); background: #f9fcff; box-shadow: 0 24px 80px #16395855; overflow: hidden; }
.assistant-dialog::backdrop { background: #102b4a76; backdrop-filter: blur(5px); }
.assistant-card { display: flex; flex-direction: column; max-height: min(770px,calc(100dvh - 34px)); }
.assistant-head { display: flex; align-items: center; gap: 12px; padding: 15px 17px; border-bottom: 1px solid #dbe8f6; background: linear-gradient(120deg,#f7fbff,#e1efff); }
.assistant-head > img { width: 52px; height: 52px; flex: none; border-radius: 50%; object-fit: contain; }
.assistant-head > div { flex: 1; min-width: 0; }
.assistant-head h2 { font-size: 17px; color: #153c65; font-weight: 750; }
.assistant-head p { font-size: 12px; color: #53708c; }
.assistant-icon-btn { display: grid; place-items: center; flex: none; width: 38px; height: 38px; padding: 0; border-radius: 9px; border: 1px solid #c5d9ed; background: #f5faff; color: #2b5279; }
.assistant-icon-btn:hover,.assistant-icon-btn[aria-pressed=true] { background: #d7ebff; }
.assistant-messages { display: flex; flex: 1 1 auto; flex-direction: column; gap: 12px; padding: 17px; min-height: 160px; max-height: 55dvh; overflow: auto; overscroll-behavior: contain; }
.assistant-message { display: flex; align-items: flex-start; gap: 8px; min-width: 0; }
.assistant-message > img { flex: none; border-radius: 50%; object-fit: contain; }
.assistant-message p { max-width: 86%; margin: 0; padding: 10px 12px; background: #eaf3fd; color: #264765; border-radius: 4px 12px 12px 12px; font-size: 13px; overflow-wrap: anywhere; }
.assistant-message.user { justify-content: flex-end; }
.assistant-message.user p { background: #174b7e; color: #fff; border-radius: 12px 4px 12px 12px; }
.assistant-confirm { display: grid; gap: 9px; margin-left: 35px; padding: 13px; border: 1px solid #b7d0e8; border-radius: 12px; background: #fff; font-size: 13px; }
.assistant-confirm label { font-size: 12px; color: #456481; }
.assistant-confirm input:not([type=checkbox],[type=radio]) { min-height: 36px; width: 100%; border-color: #bad0e5; font-size: 13px; padding: 6px 9px; }
.assistant-confirm p { color: #58738e; font-size: 12px; }
.assistant-actions { display: flex; justify-content: flex-end; gap: 8px; }
.assistant-primary,.assistant-secondary { display: inline-flex; align-items: center; justify-content: center; gap: 7px; min-height: 35px; padding: 6px 13px; border-radius: 8px; font-size: 13px; font-weight: 650; }
.assistant-primary { background: #164b7c; color: #fff; border: 1px solid #164b7c; }
.assistant-primary:hover:not(:disabled) { background: #0d355f; }
.assistant-secondary { background: #f3f8fd; color: #2d5276; border: 1px solid #c7daec; }
.assistant-suggestions { display: flex; flex-wrap: wrap; gap: 7px; padding: 0 17px 10px; }
.assistant-suggestions button { display: inline-flex; align-items: center; gap: 5px; color: #245788; background: #eff7ff; border: 1px solid #c9def1; padding: 6px 9px; border-radius: 8px; font-size: 12px; }
.assistant-suggestions button:hover { background: #dcecff; }
.assistant-compose { display: flex; align-items: center; gap: 7px; padding: 12px 17px 5px; border-top: 1px solid #d8e5f1; }
.assistant-compose input:not([type=checkbox],[type=radio]) { flex: 1; min-width: 0; min-height: 40px; padding: 8px 10px; font-size: 14px; border-color: #c1d3e5; }
.assistant-send { display: grid; place-items: center; flex: none; width: 40px; height: 40px; padding: 0; border: 1px solid #164b7c; border-radius: 9px; color: #fff; background: #164b7c; }
.assistant-disclaimer { padding: 3px 17px 11px; color: #607b94; font-size: 10px; text-align: center; }

@container campus-shell (min-width: 761px) and (max-width: 1050px) {
  .login-topbar { padding-inline: 28px; gap: 12px; }
  .login-brand { gap: 9px; }
  .login-brand strong { font-size: 22px; }
  .login-brand small { font-size: 8px; }
  .login-body { grid-template-columns: minmax(0,1fr) minmax(340px,.94fr); padding-inline: 28px; gap: 20px; }
  .login-panel { padding: 24px; }
  .login-campus-caption h2 { font-size: clamp(35px,4.6cqw,50px); }
  .login-device-switch { gap: 2px; }
  .login-device-switch button { padding-inline: 8px; }
}
@container campus-shell (min-width: 761px) {
  @media (max-height: 820px) {
    .login-topbar { padding-top: 12px; }
    .login-body { padding-block: 12px 16px; }
    .login-panel { padding-block: 18px 16px; }
    .login-panel:has(.login-return) { padding-block: 12px 10px; }
    .login-heading h1 { font-size: clamp(37px,3.35cqw,50px); }
    .login-heading { margin-bottom: 10px; }
    .login-form-fields { gap: 9px; }
    .login-entry-switch button { min-height: 36px; }
    .login-submit { min-height: 46px; margin-top: 10px; }
    .login-assistant { min-height: 65px; margin-top: 6px; }
    .login-mascot { width: 57px; }
    .login-footer { min-height: 40px; padding-block: 9px; }
  }
  @media (max-height: 690px) {
    .login-topbar { padding-top: 9px; }
    .login-school-emblem { width: 48px; }
    .login-panel { padding-block: 15px 13px; }
    .login-body { padding-block: 8px 12px; }
    .login-heading h1 { font-size: 36px; margin-block: 5px 4px; }
    .login-heading p { font-size: 13px; }
    .login-form-fields { gap: 7px; }
    .login-assistant { min-height: 60px; }
    .login-mascot { width: 49px; }
  }
}
@container campus-shell (max-width: 760px) {
  .login-gateway { min-height: 100dvh; grid-template-rows: auto 1fr auto; background: linear-gradient(180deg,#b9ddfa 0,#e4f1ff 300px,#f4f8fe 100%); }
  .login-scene { height: 295px; }
  .login-campus-image { width: 100%; object-position: 50% 46%; mask-image: linear-gradient(180deg,#000 0%,#000 62%,transparent 100%); }
  .login-scene::after { mask-image: none; background: linear-gradient(180deg,#f3f9ffe0,#f3f9ff48 19%,transparent 36%,#132e4a80 70%,#e5f1fc 100%); }
  .login-topbar { flex-wrap: wrap; align-items: center; row-gap: 12px; padding: 16px 17px 0; }
  .login-brand { width: 100%; gap: 8px; }
  .login-school-emblem { width: 39px; }
  .login-school-name { flex: 1; }
  .login-brand strong { font-size: clamp(15px,4.55cqw,23px); }
  .login-brand small { font-size: 7px; letter-spacing: .015em; }
  .login-product-name small { font-size: 7px; letter-spacing: .08em; }
  .login-brand-divider { height: 33px; }
  .login-device-switch { margin-left: auto; gap: 4px; }
  .login-device-switch button { padding: 4px 9px; min-height: 30px; font-size: 11px; background: #f4faff99; }
  .login-device-switch button svg { width: 15px; height: 15px; }
  .login-body { grid-template-columns: minmax(0,1fr); align-items: start; gap: 13px; padding: 15px 13px 18px; }
  .login-campus-caption { padding: 0 6px; min-height: 76px; align-self: end; }
  .login-campus-caption h2 { font-size: 29px; margin-bottom: 2px; }
  .login-campus-description { font-size: 14px; letter-spacing: .045em; }
  .login-campus-caption p { font-size: 8px; margin-top: 3px; }
  .login-caption-accent { display: none; }
  .login-panel { justify-self: center; max-width: 560px; padding: 22px 20px 17px; border-radius: 19px; background: linear-gradient(140deg,#f9fcfff5,#e9f3fffa); }
  .login-heading { margin-bottom: 14px; }
  .login-heading h1 { font-size: 38px; margin: 7px 0 4px; }
  .login-heading p { font-size: 13px; }
  .login-form-fields { gap: 11px; }
  .login-entry-switch button { min-height: 40px; font-size: 14px; }
  .login-input-wrap { min-height: 46px; padding-inline: 10px; }
  .login-input-wrap input:not([type=checkbox],[type=radio]) { font-size: 16px; }
  .login-submit { min-height: 49px; font-size: 17px; }
  .login-mascot { width: clamp(49px,15cqw,66px); }
  .login-assistant { padding: 8px 10px; min-height: 70px; gap: 9px; border-radius: 13px; }
  .login-assistant-copy strong { font-size: 14px; }
  .login-assistant-copy small { font-size: 11px; }
  .login-footer { font-size: 10px; padding: 10px 17px; gap: 7px; background: #f4f9ff; }
  .login-footer-lockup { gap: 6px; }
  .login-footer-status { font-size: 10px; }
  .login-demo-popover { position: relative; bottom: auto; margin-top: 4px; box-shadow: none; }
}
@container campus-shell (max-width: 340px) {
  .login-topbar { padding-inline: 12px; }
  .login-brand { gap: 6px; }
  .login-school-emblem { width: 32px; }
  .login-brand small { font-size: 6px; }
  .login-panel { padding-inline: 14px; }
  .login-body { padding-inline: 9px; }
  .login-assistant-copy strong { font-size: 13px; }
  .login-assistant-copy small { font-size: 10px; }
  .login-assistant > svg { width: 17px; }
  .assistant-confirm { margin-left: 0; }
}
@media (prefers-reduced-motion: reduce) { .login-panel,.login-campus-caption { animation: none; } .login-panel button,.login-input-wrap,.login-submit svg { transition: none; } }
</style>
