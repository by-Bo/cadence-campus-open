<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import type { Photo } from './model'
const props = withDefaults(defineProps<{ modelValue: Photo[]; label: string; deferred?: boolean; max?: number }>(), { max: 3 })
const emit = defineEmits<{ 'update:modelValue': [Photo[]]; pending: [number] }>()
type Item = { id: string; file: File; state: '待上传'|'上传中'|'上传失败'|'已上传'; error?: string; photo?: Photo }
const files = ref<Item[]>([])
const error = ref('')
let mounted = true
onUnmounted(()=>{ mounted=false })
let uploadedPhotos: Photo[] | undefined
async function emitPhotos(value: Photo[]) {
  uploadedPhotos = value
  emit('update:modelValue', value)
  await nextTick()
  uploadedPhotos = undefined
}
const pending = computed(() => files.value.filter(item => item.state !== '已上传').length)
watch(pending, value => emit('pending', value), {flush:'sync'})
async function upload(item: Item) {
  item.state = '上传中'
  try {
    const data = await new Promise<string>((resolve,reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(String(reader.result))
      reader.onerror = () => reject(new Error('读取失败，请重试。'))
      reader.readAsDataURL(item.file)
    })
    const preview = new Image()
    preview.src = data
    await preview.decode()
    if (!mounted || !files.value.some(row => row.id===item.id)) return
    item.photo = {name:item.file.name,url:data}
    await emitPhotos([...(uploadedPhotos ?? props.modelValue),item.photo])
    item.state = '已上传'
  } catch {
    item.error = '无法读取图像，请重试或更换文件。'
    item.state = '上传失败'
  }
}
async function pick(event: Event) {
  const input = event.target as HTMLInputElement
  error.value = ''
  const incoming = Array.from(input.files ?? [])
  input.value = ''
  for (const file of incoming) {
    if (!mounted) return
    if (!['image/jpeg','image/png','image/webp'].includes(file.type) || file.size > 512 * 1024 || !file.size) {
      error.value = '每张图片须为 JPG、PNG 或 WebP，大小为 1 B 至 512 KB。'
      continue
    }
    if (pending.value + (uploadedPhotos ?? props.modelValue).length >= props.max) {
      error.value = '最多可添加 '+props.max+' 张图片。'
      break
    }
    const item = ref<Item>({id:crypto.randomUUID(),file,state:'待上传'}).value
    files.value.push(item)
    if (!props.deferred) await upload(item)
  }
}
function remove(item: Item) {
  if (item.photo) removePhoto(item.photo)
  else files.value = files.value.filter(row => row.id!==item.id)
}
function removePhoto(photo: Photo) {
  const list = uploadedPhotos ?? props.modelValue
  const index = list.findIndex(row => row === photo)
  if(index >= 0) void emitPhotos(list.filter((_,i) => i!==index))
  files.value = files.value.filter(row => row.photo !== photo)
}
</script>
<template>
  <div class="photo-control">
    <label>{{ label }}<input type="file" multiple accept="image/jpeg,image/png,image/webp" @change="pick"></label>
    <small>JPG、PNG、WebP，每张最多 512 KB，最多 {{ max }} 张</small>
    <p v-if="error" role="alert" class="op-error">{{ error }}</p>
    <div v-for="item in files.filter(item=>item.state!=='已上传')" :key="item.id" class="action-row">
      <span>{{ item.file.name }} · {{ item.state }} <small v-if="item.state==='上传失败'">{{ item.error }}</small></span>
      <button v-if="item.state==='待上传' || item.state==='上传失败'" class="secondary" type="button" @click="upload(item)">{{ item.state==='上传失败'?'重试':'上传' }}</button>
      <button class="secondary" type="button" @click="remove(item)">移除</button>
    </div>
    <div v-if="modelValue.length" class="photo-grid">
      <div v-for="(photo,index) in modelValue" :key="index"><img :src="photo.url" :alt="photo.name"><button class="secondary" type="button" :aria-label="'移除 ' + photo.name" @click="removePhoto(photo)">移除</button></div>
    </div>
  </div>
</template>
<style scoped>
.photo-control {display:grid;gap:.4rem}
.photo-grid {display:flex;flex-wrap:wrap;gap:.5rem}
.photo-grid>div,.action-row {display:flex;align-items:center;gap:.5rem;flex-wrap:wrap}
.photo-grid img {width:5.5rem;height:5.5rem;object-fit:cover;border-radius:.4rem}
</style>
