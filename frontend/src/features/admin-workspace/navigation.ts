import { LayoutDashboard, ShieldCheck, GraduationCap, CalendarDays, UsersRound, Wrench, Megaphone, Bot, ChartNoAxesCombined, Settings2 } from 'lucide-vue-next'

export const adminGroups = [
  { id:'overview', title:'运营总览', icon:LayoutDashboard, pages:['A02'], asset:'campus-overview', description:'校园运营态势与重点事项' },
  { id:'identity', title:'统一身份治理', icon:ShieldCheck, pages:['A03','A04','A05'], asset:'identity', description:'账号、角色、组织与授权管理' },
  { id:'academic', title:'数字教学管理', icon:GraduationCap, pages:['A07','A11','A12','A13','A14','A15','A16','A17'], asset:'academic', description:'课程、排课、成绩、考试与考勤' },
  { id:'resource', title:'校园资源调度', icon:CalendarDays, pages:['A06','A25','A26','A27'], asset:'resource', description:'空间台账、资源日历与预约闭环' },
  { id:'students', title:'智慧学生事务', icon:UsersRound, pages:['A18','A19','A20','A21','A28','A29','A30','A33'], asset:'student-service', description:'学生事务、住宿、活动及反馈' },
  { id:'facilities', title:'后勤服务保障', icon:Wrench, pages:['A22','A23','A24','A31','A32'], asset:'facilities', description:'报修调度、维修保障与失物认领' },
  { id:'publishing', title:'校园门户与消息', icon:Megaphone, pages:['A08','A09','A10','A34','M35','M36'], asset:'campus-model', description:'公告、办事指南及定向消息' },
  { id:'ai', title:'AI 智能管理', icon:Bot, pages:['A35'], asset:'', description:'校园知识、问答反馈与模型治理' },
  { id:'analytics', title:'数据决策分析', icon:ChartNoAxesCombined, pages:['A36'], asset:'campus-overview', description:'运营指标、业务分析与风险预警' },
  { id:'system', title:'系统运维治理', icon:Settings2, pages:['A37','A38','A39','A40','M38','M39','M40'], asset:'identity', description:'参数、字典、日志与个人设置' },
] as const

export function adminGroupFor(page:string) {
  return adminGroups.find(g=>(g.pages as readonly string[]).includes(page))
}
export function adminImage(name:string){return import.meta.env.BASE_URL+'images/admin/'+name+'.webp'}
export const campusMascot = import.meta.env.BASE_URL+'images/cadence-login-assistant.jpg'
export const campusEmblem = import.meta.env.BASE_URL+'images/ecut-official-emblem.png'
