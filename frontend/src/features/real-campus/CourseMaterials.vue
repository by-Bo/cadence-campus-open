<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Download, FileText, Upload } from 'lucide-vue-next'
import { fileApi, type FileAttachment } from '../../services/apiContracts'

const props = defineProps<{ teachingClassId: string; canUpload: boolean }>()
const kind = 'COURSE_MATERIAL'
const files = ref<FileAttachment[]>([])
const busy = ref(false)
const downloading = ref('')
const error = ref('')

async function load() {
  busy.value = true
  error.value = ''
  try {
    files.value = await fileApi.list(kind, props.teachingClassId)
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '读取课件失败'
  } finally {
    busy.value = false
  }
}

async function upload(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || busy.value) return
  busy.value = true
  error.value = ''
  try {
    const type = file.name.toLowerCase().endsWith('.md') ? 'text/markdown' :
      file.name.toLowerCase().endsWith('.txt') ? 'text/plain' : file.type
    await fileApi.upload(kind, props.teachingClassId, new File([file], file.name, { type }))
    await load()
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '上传课件失败'
  } finally {
    busy.value = false
  }
}

async function download(file: FileAttachment) {
  if (downloading.value) return
  downloading.value = file.fileId
  error.value = ''
  try {
    const blob = await fileApi.download(file.fileId)
    const location = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = location
    link.download = file.originalName
    link.click()
    window.setTimeout(() => URL.revokeObjectURL(location), 1000)
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '下载课件失败'
  } finally {
    downloading.value = ''
  }
}

onMounted(() => void load())
</script>

<template>
  <section class="course-materials" aria-label="课程资料">
    <div class="section-head">
      <h2><FileText :size="20"/>课程资料</h2>
      <label v-if="canUpload" class="secondary material-upload">
        <Upload :size="16"/> 上传课件
        <input type="file" accept=".pdf,.txt,.md" :disabled="busy" @change="upload">
      </label>
    </div>
    <p v-if="error" role="alert">{{error}}</p>
    <p v-if="busy" role="status">正在同步课件…</p>
    <ul v-if="files.length">
      <li v-for="file in files" :key="file.fileId">
        <span>{{file.originalName}}</span>
        <button type="button" class="secondary material-download" :disabled="!!downloading" @click="download(file)">
          <Download :size="16"/> {{downloading === file.fileId ? '下载中…' : '下载'}}
        </button>
      </li>
    </ul>
    <p v-else-if="!busy && !error" class="muted">暂无可下载的课程资料。</p>
  </section>
</template>

<style scoped>
.course-materials { margin: 16px 0; padding: 16px; border: 1px solid #d6e2f2; border-radius: 14px; background: #f3f7fd; }
.course-materials h2, .material-upload, .material-download { display: inline-flex; align-items: center; gap: 8px; }
.course-materials ul { margin: 0; padding: 0; list-style: none; }
.course-materials li { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 10px 0; border-top: 1px solid #d6e2f2; }
.course-materials li span { overflow-wrap: anywhere; }
.material-upload { position: relative; cursor: pointer; }
.material-upload input { position: absolute; inset: 0; opacity: 0; width: 100%; cursor: pointer; }
.material-upload:focus-within { outline: 2px solid #235ea3; outline-offset: 2px; }
.material-download { flex-shrink: 0; }
</style>
