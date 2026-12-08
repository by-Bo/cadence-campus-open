<script setup lang="ts">
import { ref } from 'vue'
import { FEEDBACK_CATEGORIES, feedbackApi } from '../feedbackApi'
import { errorText, useRouterLink } from '../lib'

defineProps<{ ownHeading?: boolean }>()

const nav = useRouterLink()
const category = ref<string>('DORM')
const description = ref('')
const submitting = ref(false)
const error = ref('')
const created = ref<{ id: string; categoryLabel: string } | null>(null)
const department = () => FEEDBACK_CATEGORIES.find(item => item.code === category.value)?.department ?? '管理员'

const submit = async () => {
  error.value = ''
  if (description.value.trim().length < 10) { error.value = '请至少填写 10 个字，说明具体时间、地点与问题'; return }
  submitting.value = true
  try {
    const result = await feedbackApi.submit({ categoryCode: category.value, description: description.value.trim() })
    created.value = { id: result.id, categoryLabel: result.categoryLabel }
  } catch (e) {
    error.value = errorText(e)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <header v-if="ownHeading" class="sc-head">
    <div>
      <p class="sc-kicker"><i></i>学生事务 · 意见反馈</p>
      <h1>提交意见反馈</h1>
      <p>按分类自动分派到后勤、教务或运营部门，回复后可评分，也可在关闭前补充说明。</p>
    </div>
    <button class="secondary" type="button" @click="nav.go('M34')">我的反馈</button>
  </header>

  <div v-if="created" class="sc-card">
    <header><h2>反馈已提交</h2><span class="sc-chip warn">待处理</span></header>
    <div class="sc-kv">
      <div><span>反馈编号</span><b>{{ created.id.slice(0, 8) }}</b></div>
      <div><span>分类</span><b>{{ created.categoryLabel }}</b></div>
      <div><span>处理部门</span><b>{{ department() }}</b></div>
    </div>
    <div class="sc-actions" style="margin-top:18px">
      <button class="primary" type="button" @click="nav.go('M34', { id: created.id })">查看处理进度</button>
      <button class="text-btn" type="button" @click="created = null; description = ''">继续提交</button>
    </div>
  </div>

  <div v-else class="sc-split">
    <form class="sc-card sc-form" @submit.prevent="submit">
      <header><h2>反馈内容</h2><span class="sc-note">分类决定受理部门与时限</span></header>
      <div class="sc-field">
        <span>反馈分类</span>
        <div class="sc-pill-tabs" role="group" aria-label="反馈分类">
          <button v-for="item in FEEDBACK_CATEGORIES" :key="item.code" type="button" :aria-pressed="category === item.code" @click="category = item.code">{{ item.label }}</button>
        </div>
        <small>当前将提交给：{{ department() }}</small>
      </div>
      <label class="sc-field">
        <span>问题描述</span>
        <textarea v-model="description" rows="6" maxlength="500" placeholder="请写明时间、地点、现象与影响，例如：D1-101 空调连续两晚不制冷，已影响休息"></textarea>
        <small>{{ description.length }}/500</small>
      </label>
      <div class="sc-error" v-if="error"><span>{{ error }}</span><button class="text-btn" type="button" @click="error = ''">关闭</button></div>
      <div class="sc-actions">
        <button class="primary" type="submit" :disabled="submitting">{{ submitting ? '提交中…' : '提交反馈' }}</button>
        <button class="secondary" type="button" @click="description = ''">清空</button>
      </div>
    </form>

    <aside class="sc-card">
      <header><h2>处理流程</h2></header>
      <ol class="sc-timeline">
        <li><b>提交</b><small>生成唯一反馈编号，重复提交会被幂等键拦截。</small></li>
        <li><b>分派</b><small>按分类路由到对应部门；也可由管理员指定处理人。</small></li>
        <li><b>回复 / 补充</b><small>处理人给出正式回复，学生可继续追加说明。</small></li>
        <li><b>评价与关闭</b><small>1–5 分评价后流程关闭；未解决会自动标记逾期。</small></li>
      </ol>
    </aside>
  </div>
</template>
