-- Demo notices & versioned guides (idempotent; re-running preserves existing rows).
INSERT INTO portal_notice (id, title, body, visible_roles, scope_type, scope_id, status, published_at, created_by, updated_by, is_demo)
SELECT 'notice-demo-01', '关于第三、四教学楼教室在线预约开放的通知', '第三教学楼与第四教学楼开放教室已统一接入校园综合管理平台，师生可通过移动 H5 或智能助手查询实时空闲时段并提交预约。', '*', 'ALL', '*', 'PUBLISHED', '2026-11-20 09:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_notice WHERE id = 'notice-demo-01');

INSERT INTO portal_notice (id, title, body, visible_roles, scope_type, scope_id, status, published_at, created_by, updated_by, is_demo)
SELECT 'notice-demo-02', '软件2401班课程设计与教室使用提醒', '请软件2401班同学提前在移动端预约讨论教室，8人以上或使用投影设备须经资源运营管理员审核后到场核销。', ',student,counselor,', 'CLASS', 'class-demo', 'PUBLISHED', '2026-11-22 10:00:00', 'counselor-01', 'counselor-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_notice WHERE id = 'notice-demo-02');

-- 1. 教室与场地预约管理规定（v1 已撤回旧版，v2 当前生效版）
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-room-booking', 'ROOM_BOOKING', '教室与场地预约管理规定', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-room-booking');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-room-booking-v1', 'guide-room-booking', 1, '旧版规则（已撤回）：教室借用需提前7天提交纸质申请单至教务处盖章。', '*', 'ALL', '*', 'WITHDRAWN', '2025-09-01 00:00:00', '2026-08-31 23:59:59', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-room-booking-v1');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-room-booking-v2', 'guide-room-booking', 2,
'第一条 适用范围：学生与教师均可在平台实时查询第三教学楼（T3）与第四教学楼（T4）的开放教室与研讨室，预约时段按5分钟对齐，支持在线提交申请，无需提前7天纸质盖章。
第二条 审批条件：8人及以上团体讨论或申请使用投影仪等多媒体设备时，提交预约后须经对应楼栋资源运营管理员审批通过方可使用；审批前预约处于待审核状态并临时占位。
第三条 到场核销与爽约规则：预约审批通过后，系统在开始时间至15分钟核销宽限期内展示一次性二维码与8位短码凭证，须由授权管理员扫码或输码核销入场；超过15分钟宽限期未核销将记为爽约并自动释放剩余时段。取消预约须在开始前于移动端办理。',
'*', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-room-booking-v2');

-- 2. 教务调课覆盖内部细则（仅教务与系统管理员可见，用于越权隔离验证）
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-staff-internal', 'STAFF_OVERRIDE_POLICY', '教务调课覆盖预约内部细则', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-staff-internal');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-staff-internal-v1', 'guide-staff-internal', 1,
'第一条 调课覆盖审批权限：仅具备独立调课覆盖权限的教务管理员与系统管理员可在预览受影响未来预约清单并填写覆盖原因后执行二次确认覆盖，系统在同一事务内退订受影响预约并发送退订通知。',
',academic,admin,', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-staff-internal-v1');

-- 3. 2025年寒假临时教室开放通知（已过生效期，用于过期资料过滤验证）
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-expired-promo', 'EXPIRED_ROOM_RULE', '2025年寒假临时教室开放通知', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-expired-promo');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-expired-promo-v1', 'guide-expired-promo', 1,
'2025年寒假期间仅开放第三教学楼一层自习教室，无需预约即可进入。',
'*', 'ALL', '*', 'PUBLISHED', '2025-01-10 00:00:00', '2025-02-20 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-expired-promo-v1');

-- 4. 学生请假与销假办事指南
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-leave-policy', 'LEAVE_POLICY', '学生请假与销假办事指南', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-leave-policy');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-leave-policy-v1', 'guide-leave-policy', 1,
'第一条 请假审批流程：学生须在移动端提交请假起止时段、事由及证明材料，由所带班级辅导员审批；审批前学生可自助撤回，提交时系统自动拦截重叠时段。
第二条 销假手续：请假获批后，学生返校须主动在请假详情发起销假，由辅导员确认后完成销假闭环；逾期未销假系统将产生去重催办提醒。',
',student,counselor,teacher,admin,', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-leave-policy-v1');

-- 5. 校园设施报修与现场维修指南
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-repair-policy', 'REPAIR_POLICY', '校园设施报修与现场维修指南', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-repair-policy');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-repair-policy-v1', 'guide-repair-policy', 1,
'第一条 报修与派单：师生可通过移动端选择校园地点并上传故障照片提交报修，系统依据故障描述建议类别，后勤按区域与类别派单给维修人员现场接单处理。
第二条 完工确认与返修：维修人员上传完工凭证后工单进入待确认状态，报修人可在72小时内确认完成并评价，若故障未解决可申请返修；满72小时仍无操作将由系统自动确认完成。',
'*', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-repair-policy-v1');

-- 6. 课程成绩发布与更正说明
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-score-policy', 'SCORE_POLICY', '课程成绩发布与更正说明', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-score-policy');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-score-policy-v1', 'guide-score-policy', 1,
'第一条 分项权重与发布：教学班配置成绩分项构成时，各项权重合计必须等于100%；成绩经预检校验无误后整批导入并发布快照，学生仅可查询本人已发布版本。
第二条 成绩更正留痕：已发布成绩如确需更正，教务管理员或授权教师须填写更正理由，系统保留原值、新值、责任人与完整审计快照。',
',student,teacher,academic,admin,', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-score-policy-v1');

-- 7. 统一账号首次改密与密码找回指南
INSERT INTO portal_guide (id, guide_code, title, enabled, created_by, updated_by, is_demo)
SELECT 'guide-account-policy', 'ACCOUNT_POLICY', '统一账号首次改密与密码找回指南', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide WHERE id = 'guide-account-policy');

INSERT INTO portal_guide_version (id, guide_id, version_no, content, visible_roles, scope_type, scope_id, status, effective_from, effective_to, created_by, updated_by, is_demo)
SELECT 'guide-account-policy-v1', 'guide-account-policy', 1,
'第一条 首次登录强制改密：管理员创建的初始学号或工号首次登录时必须先修改初始密码，改密完成前仅开放必要账号安全操作。
第二条 密码找回流程：忘记密码可在未登录状态提交核验申请并保存申请号与查询密钥，经管理员线下核验身份后获取短时一次性重置码重设密码，重置后全部旧会话即时失效。',
'*', 'ALL', '*', 'PUBLISHED', '2026-09-01 00:00:00', '2027-09-01 00:00:00', 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM portal_guide_version WHERE id = 'guide-account-policy-v1');
