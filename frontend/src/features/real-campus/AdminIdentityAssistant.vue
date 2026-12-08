<script setup lang="ts">
import { computed, onUnmounted, ref, useId } from 'vue'
import { campusMascot } from '../admin-workspace/navigation'
import { request } from '../../services/api'

type Operation = 'CREATE' | 'ENABLE' | 'DISABLE' | 'QUERY'
interface Preview {
  operation: Operation; mode: 'DEEPSEEK' | 'LOCAL'; ticket: string | null; expiresAt: number
  accountNo: string; displayName: string; roles: string[]; enabled: boolean; message: string
}
interface Execution {
  operation: Operation; accountNo: string; displayName: string; enabled: boolean
  initialPassword: string | null; message: string
}
const props = withDefaults(defineProps<{embedded?:boolean}>(), { embedded:false })
const commandId=useId()
const emit = defineEmits<{ saved: [] }>()
const prefix = '/api/admin/ai/identity'
const opened = ref(props.embedded), text = ref(''), preview = ref<Preview | null>(null), result = ref<Execution | null>(null)
const busy = ref(false), confirmed = ref(false), error = ref(''), notice = ref(''), now = ref(Date.now())
const reveal = ref(false)
let alive = true
const timer = window.setInterval(() => { now.value = Date.now() }, 1000)
const seconds = computed(() => Math.max(0, Math.ceil(((preview.value?.expiresAt ?? 0) - now.value) / 1000)))
const labels: Record<Operation,string> = { CREATE:'创建账号', ENABLE:'恢复账号', DISABLE:'停用账号', QUERY:'查询账号' }
const confirmLabels: Record<Operation,string> = { CREATE:'确认创建', ENABLE:'确认恢复', DISABLE:'确认停用', QUERY:'确认' }
const resultLabels: Record<Operation,string> = { CREATE:'账号创建成功', ENABLE:'账号已恢复', DISABLE:'账号已停用', QUERY:'查询成功' }
const roleName: Record<string,string> = {student:'学生',teacher:'教师',admin:'管理员'}
const examples = [
  { label:'创建学生', text:'创建学生账号，姓名演示学生，学号20269999' },
  { label:'创建教师', text:'创建教师账号，姓名演示教师，工号T20269999' },
  { label:'查询账号', text:'帮我查一下学号 20269999 的账号状态' },
  { label:'停用账号', text:'停用账号 20269999' },
  { label:'恢复账号', text:'帮我恢复学号 20269999 的账号' },
]
function useExample(value:string) { text.value=value; opened.value=true }
function sendOnEnter(event:KeyboardEvent) {
  if (event.isComposing || event.keyCode === 229 || event.shiftKey || event.repeat) return
  event.preventDefault()
  void propose()
}
async function propose() {
  if(busy.value || !text.value.trim())return
  busy.value=true; error.value='';notice.value='';preview.value=null;result.value=null;reveal.value=false;confirmed.value=false
  try{
    const data=await request<Preview>(prefix+'/preview',{method:'POST',body:{text:text.value.trim()}})
    if(alive){preview.value=data;now.value=Date.now()}
  } catch(e){if(alive)error.value=e instanceof Error?e.message:'解析失败，请重新输入'}
  finally{if(alive)busy.value=false}
}
async function cancel() {
  if(busy.value)return
  const ticket=preview.value?.ticket
  busy.value=true; error.value='';notice.value=''
  try{
    if(ticket)await request(prefix+'/cancel',{method:'POST',body:{ticket}})
    if(alive){preview.value=null;confirmed.value=false;notice.value='已取消，未修改账号数据。'}
  }catch(e){if(alive){error.value=e instanceof Error?e.message:'取消失败；请等待确认凭证过期';confirmed.value=false}}
  finally{if(alive)busy.value=false}
}
async function execute() {
  const ticket=preview.value?.ticket
  if(!ticket || !confirmed.value || seconds.value<=0 || busy.value)return
  busy.value=true;error.value='';notice.value='';result.value=null
  try{
    const data=await request<Execution>(prefix+'/confirm',{method:'POST',body:{ticket,confirmed:true}})
    if(alive){result.value=data;preview.value=null;confirmed.value=false;reveal.value=false;text.value='';emit('saved');window.dispatchEvent(new Event('campus:identity-changed'))}
  }catch(e){
    if(alive){preview.value=null;confirmed.value=false;error.value=(e instanceof Error?e.message:'执行失败')+'。如网络中断，请先查询账号状态，再决定是否重试。'}
  }finally{if(alive)busy.value=false}
}
function dismissPassword(){
  if(result.value)result.value={...result.value,initialPassword:null}
  reveal.value=false
}
onUnmounted(() => {alive=false;window.clearInterval(timer);result.value=null})
</script>

<template>
  <article class="ai-identity" :class="{embedded:props.embedded}" aria-label="AI 账号管理">
    <button v-if="!props.embedded" type="button" class="assistant-toggle" :aria-expanded="opened" @click="opened=!opened">
      <img class="assistant-icon" :src="campusMascot" alt="" width="44" height="44">
      <span class="assistant-heading"><strong>AI 智能账号管理</strong><small>创建、查询、停用或恢复账号</small></span>
      <span class="assistant-open">{{ opened ? '收起' : '打开助手' }} <span aria-hidden="true">{{opened?'−':'＋'}}</span></span>
    </button>
    <div v-if="opened" class="assistant-content">
      <p class="assistant-hint">您好，我是节律校园账号助手。请告诉我需要操作的学号、工号或账号；新增账号需指定姓名和学生或教师身份。</p>
      <div class="examples">
        <button type="button" v-for="example in examples" :key="example.label" :disabled="busy" @click="useExample(example.text)">{{ example.label }}</button>
      </div>
      <form @submit.prevent="propose">
        <label :for="commandId">告诉 AI 你的需求</label>
        <textarea :id="commandId" v-model="text" :disabled="busy" maxlength="240" rows="3" placeholder="例如：帮我恢复学号 20260001 的账号" @keydown.enter="sendOnEnter"></textarea>
        <div class="assistant-actions"><small>{{text.length}} / 240 · 回车发送 · 不要输入真实密码</small><button type="submit" class="primary" :disabled="busy||!text.trim()">{{busy?'处理中…':'发送'}}</button></div>
      </form>
      <div v-if="error" class="assistant-error" role="alert">{{error}}</div>
      <p v-if="notice" role="status">{{notice}}</p>
      <div v-if="preview" class="assistant-preview" aria-live="polite">
        <div class="assistant-preview-head"><strong>{{labels[preview.operation]}}</strong><span class="mode-tag">{{preview.mode==='DEEPSEEK'?'DeepSeek 辅助识别':'本地规则识别'}}</span></div>
        <dl class="preview-fields">
          <div><dt>账号</dt><dd>{{preview.accountNo}}</dd></div>
          <div><dt>姓名</dt><dd>{{preview.displayName}}</dd></div>
          <div><dt>身份</dt><dd>{{preview.roles.map(role=>roleName[role]??role).join('、')}}</dd></div>
          <div><dt>{{preview.operation==='CREATE'?'创建后状态':'当前状态'}}</dt><dd>{{preview.enabled?'启用':'停用'}}</dd></div>
        </dl>
        <p>{{preview.message}}</p>
        <template v-if="preview.ticket">
          <p class="preview-warning" v-if="preview.operation==='DISABLE'">确认后该账号将无法继续登录，历史记录保留，不会物理删除。</p>
          <label class="confirm-label"><input type="checkbox" v-model="confirmed" :disabled="busy||seconds<=0"> 我已核对账号、姓名和操作内容，确认执行。</label>
          <div class="assistant-actions"><small>{{seconds>0?'确认剩余 '+seconds+' 秒':'预览已过期，请重新解析'}}</small>
            <button type="button" class="secondary" :disabled="busy" @click="cancel">取消</button>
            <button type="button" :class="preview.operation==='DISABLE'?'danger-button':'primary'" :disabled="busy||!confirmed||seconds<=0" @click="execute">{{confirmLabels[preview.operation]}}</button>
          </div>
        </template>
      </div>
      <div v-if="result" class="assistant-result" role="status">
        <strong>✓ {{resultLabels[result.operation]}}</strong>
        <p>{{result.displayName}} · {{result.accountNo}} · {{result.enabled?'启用':'停用'}}</p>
        <p>{{result.message}}</p>
        <div v-if="result.initialPassword" class="password-box">
          <label>一次性初始密码 <input readonly :type="reveal?'text':'password'" :value="result.initialPassword" autocomplete="off"></label>
          <div class="assistant-actions">
            <button type="button" class="secondary" @click="reveal=!reveal">{{reveal?'隐藏':'显示'}}密码</button>
            <button type="button" class="secondary" @click="dismissPassword">已记录，清除密码</button>
          </div>
        </div>
        <p v-if="result.operation==='CREATE'&&!result.initialPassword">初始密码已清除；需要重置时请使用正式账号管理功能。</p>
      </div>
      <p class="assistant-foot">仅全校授权管理员可操作普通师生账号 · 二次确认 · 审计记录 · 不会向大模型发送姓名、编号或密码</p>
    </div>
  </article>
</template>

<style scoped>
.ai-identity{margin:16px 0 24px;border:1px solid #bad1ed;border-radius:14px;background:linear-gradient(135deg,#f8fbff,#eef5fd);color:#17345b;overflow:hidden;box-shadow:0 4px 15px #174b7c08}
.assistant-toggle{display:flex;align-items:center;text-align:left;gap:14px;width:100%;padding:18px 20px;border:0;background:transparent;color:inherit;cursor:pointer;box-shadow:none}
.assistant-icon{width:44px;height:44px;display:grid;place-items:center;flex-shrink:0;border-radius:12px;background:#123c6a;color:white;letter-spacing:1px;font-size:17px;font-weight:700}
.assistant-heading{display:grid;gap:5px;flex:1;min-width:0}.assistant-heading strong{font-size:18px}.assistant-heading small,.assistant-foot,.assistant-actions small{font-size:12px;color:#486586}
.assistant-open{white-space:nowrap;font-size:13px;color:#174c86;font-weight:600}
.assistant-content{border-top:1px solid #cbdced;padding:18px 20px 14px;display:grid;gap:14px}
.assistant-hint{margin:0;line-height:1.7}.examples{display:flex;flex-wrap:wrap;gap:8px}
.examples button,.mode-tag{border:1px solid #bad1eb;background:#fff;color:#204e80;border-radius:8px;padding:5px 10px;font-size:12px}
.assistant-content form{display:grid;gap:7px}.assistant-content label{font-weight:600;font-size:13px}
.assistant-content textarea{box-sizing:border-box;width:100%;padding:11px 12px;border:1px solid #a9c2e0;background:#fff;border-radius:9px;resize:vertical;color:#132d4d;font:inherit;min-height:76px}
.assistant-actions{display:flex;align-items:center;flex-wrap:wrap;gap:10px;justify-content:flex-end}.assistant-actions small{margin-right:auto}
.assistant-actions button{min-height:36px;padding:7px 13px}.assistant-preview,.assistant-result{padding:15px;border:1px solid #b7cde5;background:#fff;border-radius:10px}
.assistant-preview-head{display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap}
.preview-fields{display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:10px 20px;margin:14px 0}
.preview-fields dt{font-size:12px;color:#486586}.preview-fields dd{margin:4px 0 0;font-weight:600;overflow-wrap:anywhere}
.assistant-preview p,.assistant-result p{font-size:13px;line-height:1.6}.confirm-label{display:flex;align-items:center;gap:8px;margin:12px 0}.confirm-label input{width:16px;height:16px;flex-shrink:0}
.preview-warning,.assistant-error{color:#9e3a23;background:#fff4ed;padding:10px;border-radius:7px}.danger-button{background:#a83126;color:white;border:1px solid #8f2b24;border-radius:8px;font-weight:600}
.assistant-result{border-color:#a8cfb8}.assistant-result strong{color:#1b6944}.password-box{display:grid;gap:8px}.password-box label{display:grid;gap:5px}.password-box input{width:100%;box-sizing:border-box;font-family:monospace}.assistant-foot{margin:0;line-height:1.6}
button:disabled{opacity:.55;cursor:not-allowed}button:focus-visible,textarea:focus-visible,input:focus-visible{outline:2px solid #3f7bbb;outline-offset:2px}
@media(max-width:560px){.assistant-toggle,.assistant-content{padding:13px}.assistant-heading small{font-size:11px}.assistant-heading strong{font-size:15px}.assistant-icon{width:36px;height:36px}.assistant-open{font-size:12px}}
.ai-identity.embedded{margin:0;border:0;border-radius:0;background:transparent;box-shadow:none}.ai-identity.embedded .assistant-content{border:0;padding:8px 0 12px}.assistant-icon{object-fit:cover;border-radius:50%;border:1px solid #c5dbed}
</style>
