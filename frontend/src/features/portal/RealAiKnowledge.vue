<script setup lang="ts">
import { ref, watch } from 'vue'
import { assistantApi, type AiKnowledge, type AiFeedback, type AiEvalResult } from '../../services/apiContracts'
import { realModuleEnabled } from '../../services/integrationMode'
const tab = ref<'knowledge'|'feedback'|'eval'>('knowledge')
const page = ref(1)
const size = 20
const total = ref(0)
const knowledge = ref<AiKnowledge[]>([])
const feedback = ref<AiFeedback[]>([])
const evaluation = ref<AiEvalResult[]>([])
const loading=ref(false)
const failure=ref('')
let generation=0
async function reload(){
  const current=++generation
  failure.value='';loading.value=true;knowledge.value=[];feedback.value=[];evaluation.value=[];total.value=0
  try{
    const input={page:page.value,size}
    if(tab.value==='knowledge'){
      const data=await assistantApi.knowledge(input)
      if(generation===current){knowledge.value=data.items;total.value=data.total}
    }else if(tab.value==='feedback'){
      const data=await assistantApi.feedbacks(input)
      if(generation===current){feedback.value=data.items;total.value=data.total}
    }else{
      const data=await assistantApi.evalRuns(input)
      if(generation===current){evaluation.value=data.items;total.value=data.total}
    }
  }catch(e){if(generation===current)failure.value=e instanceof Error?e.message:'查询暂不可用'}
  finally{if(generation===current)loading.value=false}
}
watch(tab,()=>{page.value=1;void reload()},{immediate:true})
function changePage(step:number){page.value+=step;void reload()}
</script>

<template>
<section>
  <header class="portal-heading"><h1>问答知识与反馈</h1><p>真实知识版本、反馈记录与评测结果；不展示演示统计。</p></header>
  <div class="portal-actions" aria-label="知识与反馈筛选">
    <button type="button" :aria-pressed="tab==='knowledge'" @click="tab='knowledge'">知识切片</button>
    <button type="button" :aria-pressed="tab==='feedback'" @click="tab='feedback'">问答反馈</button>
    <button type="button" :aria-pressed="tab==='eval'" @click="tab='eval'">评测结果</button>
    <button type="button" :disabled="loading" @click="reload">刷新</button>
    <RouterLink v-if="realModuleEnabled('portal')" to="/p/A10">管理指南版本</RouterLink>
  </div>
  <p v-if="failure" class="portal-panel" role="alert">{{failure}}</p>
  <p v-if="loading" role="status">读取服务端…</p>
  <article class="portal-panel">
    <ul class="portal-list" v-if="tab==='knowledge'">
      <li v-for="item in knowledge" :key="item.id">
        <h2>{{item.title}}</h2><p>{{item.versionId}} · {{item.anchor}} · {{item.enabled?'启用':'停用'}} · {{item.status}}</p>
        <p>生效期 {{item.effectiveFrom ?? '发布后'}} 至 {{item.effectiveTo ?? '持续有效'}}</p>
        <details><summary>正文切片</summary><p class="portal-body">{{item.content}}</p></details>
      </li>
    </ul>
    <ul class="portal-list" v-else-if="tab==='feedback'">
      <li v-for="item in feedback" :key="item.id"><b>{{item.rating==='HELPFUL'?'有帮助':'无帮助'}}</b><p>问答编号 {{item.qaId}} · {{item.createdAt}}</p><p class="portal-body">{{item.comment ?? '无附加说明'}}</p></li>
    </ul>
    <ul class="portal-list" v-else>
      <li v-for="item in evaluation" :key="item.id">
        <b>{{item.caseId}} · {{item.passed?'通过':'未通过'}}</b><p>{{item.runId}} · {{item.modelVersion ?? '未记录模型版本'}} · {{item.createdAt}}</p>
        <details><summary>评测详情</summary><p class="portal-body">{{item.resultJson}}</p></details>
      </li>
    </ul>
    <p v-if="!loading && !failure && !total">当前没有记录。</p>
    <div class="portal-actions" v-if="total">
      <button type="button" :disabled="loading||page===1" @click="changePage(-1)">上一页</button>
      <span>第 {{page}} 页 / 共 {{Math.ceil(total/size)}} 页</span>
      <button type="button" :disabled="loading||page*size>=total" @click="changePage(1)">下一页</button>
    </div>
  </article>
</section>
</template>
