<script setup lang="ts">
import { catalog } from '../../pages/catalog'
import { realSession } from '../../services/realSession'
const props=defineProps<{page:string}>()
</script>
<template><section class="paper" style="padding:32px"><h1>{{catalog[props.page]?.title || '校园服务'}}</h1><p class="muted">此页面的真实接口或前端接入尚未完成。为保持数据真实，本页不会显示本地演示数据。</p><RouterLink v-if="realSession" :to="['student','teacher'].includes(realSession.activeRole)?'/p/M04':'/p/A02'">返回服务工作台</RouterLink><RouterLink v-else to="/login?real=1">使用真实账号登录</RouterLink></section></template>
