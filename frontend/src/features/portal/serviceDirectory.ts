import {
  Bell, BookOpen, CalendarCheck, CalendarDays, ClipboardList, Clock3, DoorOpen, GraduationCap,
  House, LifeBuoy, Megaphone, MessageCircle, Search, Sparkles, Ticket, Wrench,
} from 'lucide-vue-next'
import type { Component } from 'vue'
import type { RouteLocationRaw } from 'vue-router'

export type ServiceCategory = '教学' | '空间' | '事务' | '生活'
export interface ServiceLink {
  code: string
  label: string
  category: ServiceCategory
  detail: string
  icon: Component
  to: RouteLocationRaw
}
export interface ServiceLesson {
  title: string
  location: string
  start: number
  end: number
}
export interface ServicePreview {
  roomCount?: number
  roomTime?: string
  lessons?: number
  nextLesson?: ServiceLesson
  now?: number
}

const services = {
  M09: ['我的课表', '教学', '查看课程、上课地点和课件', CalendarDays],
  M11: ['我的成绩', '教学', '查看已发布的课程成绩', GraduationCap],
  M12: ['考试安排', '教学', '查看考试日期和考场', CalendarCheck],
  M13: ['考勤与签到', '教学', '查看签到任务', ClipboardList],
  M22: ['场地预约', '空间', '查空教室并提交预约', DoorOpen],
  M24: ['我的预约', '空间', '查看预约状态与凭证', Clock3],
  M14: ['请假申请', '事务', '提交请假申请', ClipboardList],
  M15: ['我的请假', '事务', '跟踪请假进度', Clock3],
  M05: ['通知公告', '事务', '查看校园通知', Megaphone],
  M07: ['办事指南', '事务', '查看办事流程和规则', BookOpen],
  M33: ['意见反馈', '事务', '向学校提交意见或建议', MessageCircle],
  M34: ['我的反馈', '事务', '查看反馈处理进度', Clock3],
  M35: ['消息中心', '事务', '查看与你有关的消息', Bell],
  M37: ['智能助手', '事务', '用一句话查询和办事', Sparkles],
  M17: ['我的宿舍', '生活', '查看宿舍及床位', House],
  M18: ['校园报修', '生活', '提交报修并跟踪进度', Wrench],
  M19: ['我的报修', '生活', '查看报修工单', LifeBuoy],
  M26: ['校园活动', '生活', '查找并报名校园活动', Ticket],
  M29: ['失物招领', '生活', '查找失物和招领信息', Search],
} satisfies Record<string, [string, ServiceCategory, string, Component]>

export function serviceLink(code: string, fallback?: string): ServiceLink {
  const details = services[code as keyof typeof services]
  const [label, category, detail, icon] = details ?? [fallback || code, '事务', '', ClipboardList]
  return { code, label, category, detail, icon, to: '/p/' + code }
}
