<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { X, MessageCircle, Sparkles } from 'lucide-vue-next'
import AdminIdentityAssistant from '../real-campus/AdminIdentityAssistant.vue'
import { campusMascot } from './navigation'

const dialog=ref<HTMLDialogElement>(), trigger=ref<HTMLButtonElement>()
const opened=ref(false)
async function open(){
 if(opened.value)return
 opened.value=true;await nextTick()
 if(dialog.value&&!dialog.value.open)dialog.value.showModal()
}
function close(){dialog.value?.close()}
function closed(){opened.value=false;void nextTick(()=>trigger.value?.focus())}
onMounted(()=>window.addEventListener('campus:open-admin-ai',open))
onUnmounted(()=>{window.removeEventListener('campus:open-admin-ai',open);if(dialog.value?.open)dialog.value.close()})
</script>
<template>
  <button ref="trigger" type="button" class="enterprise-ai-float" aria-label="打开节律 AI 智能行政助理" @click="open">
    <img :src="campusMascot" alt="" width="45" height="45">
    <span><strong>节律 AI</strong><small>智能行政助理</small></span>
    <MessageCircle :size="17" aria-hidden="true"/>
  </button>
  <dialog ref="dialog" class="enterprise-ai-dialog" aria-label="节律 AI 智能行政助理" @close="closed">
    <template v-if="opened">
      <header class="enterprise-ai-head"><img :src="campusMascot" alt="节律校园橘猫助手"><div><span><Sparkles :size="13"/> CADENCE AI</span><h2>节律 AI 智能行政助理</h2><p>自然语言 · 真实业务 · 安全确认</p></div><button type="button" aria-label="关闭智能助理" @click="close"><X :size="21"/></button></header>
      <div class="enterprise-ai-body">
        <AdminIdentityAssistant embedded/>
      </div>
      <footer>操作受服务端权限、二次确认及审计约束</footer>
    </template>
  </dialog>
</template>
<style scoped>
.enterprise-ai-float{position:fixed;right:24px;bottom:24px;z-index:60;display:flex;align-items:center;gap:10px;color:#fff;background:#102c54;border:1px solid #6d9bd4;border-radius:14px;padding:8px 13px 8px 8px;box-shadow:0 8px 25px #071b3940;cursor:pointer;text-align:left;transition:transform .15s,background .15s}
.enterprise-ai-float:hover{transform:translateY(-2px);background:#174375}.enterprise-ai-float img{border-radius:50%;width:45px;height:45px;object-fit:cover;border:1px solid #d7e9ff}.enterprise-ai-float span{display:grid;gap:2px}.enterprise-ai-float strong{font-size:14px}.enterprise-ai-float small{font-size:11px;color:#bbd6f7}
.enterprise-ai-dialog{position:fixed;inset:0 0 0 auto;margin:0;height:100dvh;max-height:100dvh;width:min(490px,100vw);max-width:100vw;border:0;padding:0;color:#162d4b;background:#f8faff;box-shadow:-10px 0 50px #0819303b;overflow-y:auto}
.enterprise-ai-dialog::backdrop{background:#061b3870;backdrop-filter:blur(2px)}
.enterprise-ai-head{position:sticky;top:0;z-index:2;background:#edf4ff;display:flex;align-items:center;gap:12px;padding:22px 20px;border-bottom:1px solid #c8d8ed}
.enterprise-ai-head img{width:70px;height:70px;border-radius:50%;object-fit:cover;border:2px solid white}
.enterprise-ai-head div{flex:1;min-width:0}.enterprise-ai-head div>span{display:flex;align-items:center;gap:4px;color:#3673aa;font:600 11px ui-monospace,monospace;letter-spacing:.1em}.enterprise-ai-head h2{font-size:18px;line-height:1.35;margin:6px 0 3px;color:#102d51}.enterprise-ai-head p{font-size:12px;color:#466889;margin:0}.enterprise-ai-head button{align-self:flex-start;background:#fff;border:1px solid #d4dfec;border-radius:7px;min-width:36px;min-height:36px;color:#294766;display:grid;place-items:center}
.enterprise-ai-body{padding:10px 19px}.enterprise-ai-dialog footer{margin:4px 18px 20px;color:#627890;font-size:12px;text-align:center}
@media(max-width:600px){.enterprise-ai-float{right:12px;bottom:12px;padding:7px;border-radius:50%}.enterprise-ai-float span,.enterprise-ai-float>svg{display:none}.enterprise-ai-head{padding:16px 13px}.enterprise-ai-body{padding:6px 12px}}
@media(prefers-reduced-motion:reduce){.enterprise-ai-float{transition:none}}
</style>
