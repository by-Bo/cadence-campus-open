<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { X, MessageCircle, Sparkles } from 'lucide-vue-next'
import CampusAssistantHub from './CampusAssistantHub.vue'
import { campusMascot } from '../admin-workspace/navigation'

const dialog = ref<HTMLDialogElement>()
const trigger = ref<HTMLButtonElement>()
const opened = ref(false)

async function open() {
  if (opened.value) return
  opened.value = true
  await nextTick()
  if (dialog.value && !dialog.value.open) dialog.value.showModal()
}

function close() {
  dialog.value?.close()
}

function closed() {
  opened.value = false
  void nextTick(() => trigger.value?.focus())
}

onMounted(() => window.addEventListener('campus:open-student-ai', open))
onUnmounted(() => {
  window.removeEventListener('campus:open-student-ai', open)
  if (dialog.value?.open) dialog.value.close()
})
</script>

<template>
  <button
    ref="trigger"
    type="button"
    class="campus-ai-float"
    aria-label="打开节律 AI 全站办事入口"
    @click="open"
  >
    <img :src="campusMascot" alt="" width="44" height="44">
    <span>
      <strong>节律 AI</strong>
      <small>全站办事入口</small>
    </span>
    <MessageCircle :size="17" aria-hidden="true" />
  </button>

  <dialog
    ref="dialog"
    class="campus-ai-dialog"
    aria-label="节律 AI 全站办事入口"
    @close="closed"
  >
    <template v-if="opened">
      <header class="campus-ai-head">
        <img :src="campusMascot" alt="节律 AI 助手">
        <div>
          <span><Sparkles :size="13" /> CADENCE AI PORTAL</span>
          <h2>节律 AI 全站办事助手</h2>
          <p>查空教室 · 订教室 · 查课表 · 传课表 · 报修请假</p>
        </div>
        <button type="button" aria-label="关闭节律 AI" @click="close">
          <X :size="20" />
        </button>
      </header>
      <div class="campus-ai-body">
        <CampusAssistantHub embedded @navigate="close" />
      </div>
      <footer class="campus-ai-foot">AI 理解需求，所有查询、权限校验与提交均由业务后端执行</footer>
    </template>
  </dialog>
</template>

<style scoped>
.campus-ai-float {
  position: fixed;
  right: 22px;
  bottom: 22px;
  z-index: 60;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
  background: #10325d;
  border: 1px solid #6b9cd4;
  border-radius: 16px;
  padding: 7px 14px 7px 8px;
  box-shadow: 0 8px 26px rgba(8, 28, 56, 0.3);
  cursor: pointer;
  text-align: left;
  transition: transform 0.15s, background 0.15s;
}
.campus-ai-float:hover { transform: translateY(-2px); background: #184780; }
.campus-ai-float img { border-radius: 50%; width: 44px; height: 44px; object-fit: cover; border: 1px solid #d7e9ff; }
.campus-ai-float span { display: grid; gap: 2px; }
.campus-ai-float strong { font-size: 14px; }
.campus-ai-float small { font-size: 11px; color: #c4ddfa; }

.campus-ai-dialog {
  position: fixed;
  inset: 0 0 0 auto;
  margin: 0;
  height: 100dvh;
  max-height: 100dvh;
  width: min(500px, 100vw);
  max-width: 100vw;
  border: 0;
  padding: 0;
  color: #162d4b;
  background: #f7faff;
  box-shadow: -10px 0 48px rgba(8, 25, 48, 0.25);
  flex-direction: column;
  overflow: hidden;
}
.campus-ai-dialog[open] { display: flex; }
.campus-ai-dialog::backdrop { background: rgba(6, 27, 56, 0.45); backdrop-filter: blur(2px); }
.campus-ai-head {
  background: #eaf3ff;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-bottom: 1px solid #c9d9ee;
  flex-shrink: 0;
}
.campus-ai-head img { width: 54px; height: 54px; border-radius: 50%; object-fit: cover; border: 2px solid #fff; }
.campus-ai-head div { flex: 1; min-width: 0; }
.campus-ai-head div > span { display: flex; align-items: center; gap: 4px; color: #2f6ca3; font: 600 10.5px ui-monospace, monospace; letter-spacing: 0.08em; }
.campus-ai-head h2 { font-size: 16px; line-height: 1.3; margin: 4px 0 2px; color: #0f2c50; }
.campus-ai-head p { font-size: 11.5px; color: #486788; margin: 0; }
.campus-ai-head button {
  align-self: flex-start;
  background: #fff;
  border: 1px solid #d2dfee;
  border-radius: 8px;
  min-width: 34px;
  min-height: 34px;
  color: #294766;
  display: grid;
  place-items: center;
  cursor: pointer;
}
.campus-ai-body { flex: 1; min-height: 0; padding: 12px 16px; display: flex; flex-direction: column; }
.campus-ai-foot { padding: 8px 16px 12px; color: #647b93; font-size: 11.5px; text-align: center; border-top: 1px solid #e1ebf7; flex-shrink: 0; }

@media (max-width: 600px) {
  .campus-ai-float { right: 12px; bottom: 14px; padding: 6px; border-radius: 50%; }
  .campus-ai-float span, .campus-ai-float > svg { display: none; }
}
</style>
