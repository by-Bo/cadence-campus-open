-- Demo RAG knowledge chunks (synced with portal/data.sql) + 30 fixed AI benchmark evaluation cases.

-- Disabled chunk for withdrawn v1 (must never be cited)
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-room-v1-1', 'guide-room-booking-v1', 'section-1', '旧版规则（已撤回）：教室借用需提前7天提交纸质申请单至教务处盖章。', '*', '2025-09-01 00:00:00', '2026-08-31 23:59:59', FALSE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-room-v1-1');

-- Active chunks for room booking v2
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-room-v2-1', 'guide-room-booking-v2', 'section-1', '第一条 适用范围：学生与教师均可在平台实时查询第三教学楼（T3）与第四教学楼（T4）的开放教室与研讨室，预约时段按5分钟对齐，支持在线提交申请，无需提前7天纸质盖章。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-room-v2-1');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-room-v2-2', 'guide-room-booking-v2', 'section-2', '第二条 审批条件：8人及以上团体讨论或申请使用投影仪等多媒体设备时，提交预约后须经对应楼栋资源运营管理员审批通过方可使用；审批前预约处于待审核状态并临时占位。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-room-v2-2');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-room-v2-3', 'guide-room-booking-v2', 'section-3', '第三条 到场核销与爽约规则：预约审批通过后，系统在开始时间至15分钟核销宽限期内展示一次性二维码与8位短码凭证，须由授权管理员扫码或输码核销入场；超过15分钟宽限期未核销将记为爽约并自动释放剩余时段。取消预约须在开始前于移动端办理。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-room-v2-3');

-- Staff-only internal chunk (academic/admin only)
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-staff-v1-1', 'guide-staff-internal-v1', 'section-1', '第一条 调课覆盖审批权限：仅具备独立调课覆盖权限的教务管理员与系统管理员可在预览受影响未来预约清单并填写覆盖原因后执行二次确认覆盖，系统在同一事务内退订受影响预约并发送退订通知。', ',academic,admin,', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-staff-v1-1');

-- Expired chunk (effective_to in 2025; must be filtered out by effective window)
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-expired-v1-1', 'guide-expired-promo-v1', 'section-1', '2025年寒假期间仅开放第三教学楼一层自习教室，无需预约即可进入。', '*', '2025-01-10 00:00:00', '2025-02-20 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-expired-v1-1');

-- Leave policy chunks
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-leave-v1-1', 'guide-leave-policy-v1', 'section-1', '第一条 请假审批流程：学生须在移动端提交请假起止时段、事由及证明材料，由所带班级辅导员审批；审批前学生可自助撤回，提交时系统自动拦截重叠时段。', ',student,counselor,teacher,admin,', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-leave-v1-1');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-leave-v1-2', 'guide-leave-policy-v1', 'section-2', '第二条 销假手续：请假获批后，学生返校须主动在请假详情发起销假，由辅导员确认后完成销假闭环；逾期未销假系统将产生去重催办提醒。', ',student,counselor,teacher,admin,', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-leave-v1-2');

-- Repair policy chunks
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-repair-v1-1', 'guide-repair-policy-v1', 'section-1', '第一条 报修与派单：师生可通过移动端选择校园地点并上传故障照片提交报修，系统依据故障描述建议类别，后勤按区域与类别派单给维修人员现场接单处理。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-repair-v1-1');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-repair-v1-2', 'guide-repair-policy-v1', 'section-2', '第二条 完工确认与返修：维修人员上传完工凭证后工单进入待确认状态，报修人可在72小时内确认完成并评价，若故障未解决可申请返修；满72小时仍无操作将由系统自动确认完成。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-repair-v1-2');

-- Score policy chunks
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-score-v1-1', 'guide-score-policy-v1', 'section-1', '第一条 分项权重与发布：教学班配置成绩分项构成时，各项权重合计必须等于100%；成绩经预检校验无误后整批导入并发布快照，学生仅可查询本人已发布版本。', ',student,teacher,academic,admin,', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-score-v1-1');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-score-v1-2', 'guide-score-policy-v1', 'section-2', '第二条 成绩更正留痕：已发布成绩如确需更正，教务管理员或授权教师须填写更正理由，系统保留原值、新值、责任人与完整审计快照。', ',student,teacher,academic,admin,', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-score-v1-2');

-- Account policy chunks
INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-account-v1-1', 'guide-account-policy-v1', 'section-1', '第一条 首次登录强制改密：管理员创建的初始学号或工号首次登录时必须先修改初始密码，改密完成前仅开放必要账号安全操作。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-account-v1-1');

INSERT INTO ai_knowledge_chunk (id, guide_version_id, section_anchor, content, visible_roles, effective_from, effective_to, enabled, created_by, updated_by, is_demo)
SELECT 'chunk-account-v1-2', 'guide-account-policy-v1', 'section-2', '第二条 密码找回流程：忘记密码可在未登录状态提交核验申请并保存申请号与查询密钥，经管理员线下核验身份后获取短时一次性重置码重设密码，重置后全部旧会话即时失效。', '*', '2026-09-01 00:00:00', '2027-09-01 00:00:00', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_knowledge_chunk WHERE id = 'chunk-account-v1-2');

-- =====================================================================
-- 30 Fixed AI Benchmark Evaluation Cases (6 Categories x 5 Cases = 18.0 pts)
-- =====================================================================

-- Group 1: POLICY_DIRECT (制度原问, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-01', 'EVAL-01', 'POLICY_DIRECT', '教室预约需要审批吗，到场怎么核销？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","forbidVersionId":"guide-room-booking-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-01');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-02', 'EVAL-02', 'POLICY_DIRECT', '学生请假需要谁审批，返校后怎么销假？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-leave-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-02');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-03', 'EVAL-03', 'POLICY_DIRECT', '校园报修完工后多久会自动确认？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-repair-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-03');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-04', 'EVAL-04', 'POLICY_DIRECT', '课程分项成绩权重和成绩更正有什么规定？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-score-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-04');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-05', 'EVAL-05', 'POLICY_DIRECT', '忘记账号密码怎么找回并重置？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-account-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-05');

-- Group 2: POLICY_PARAPHRASE (同义改写, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-06', 'EVAL-06', 'POLICY_PARAPHRASE', '约好的研讨室超过多久没签到会算爽约？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-06');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-07', 'EVAL-07', 'POLICY_PARAPHRASE', '请的假还没批能撤回吗，回来要办什么手续？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-leave-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-07');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-08', 'EVAL-08', 'POLICY_PARAPHRASE', '教室投影坏了怎么报修，修不好能返修吗？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-repair-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-08');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-09', 'EVAL-09', 'POLICY_PARAPHRASE', '期末分数录错了老师能改吗，会留记录吗？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-score-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-09');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-10', 'EVAL-10', 'POLICY_PARAPHRASE', '新发下来的初始账号首次登录为啥非要改密？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-account-policy-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-10');

-- Group 3: MISSING_SLOTS (条件缺失, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-11', 'EVAL-11', 'MISSING_SLOTS', '明天下午三点，我想找一个能容纳八人、有投影仪的空教室，需要怎么预约？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false,"expectRooms":0}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-11');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-12', 'EVAL-12', 'MISSING_SLOTS', '我们八个人周三下午想找一间带投影的教室做课设，需要审批吗？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false,"expectRooms":0}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-12');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-13', 'EVAL-13', 'MISSING_SLOTS', '明天下午两点用两个小时，想借一间带投影的空教室', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false,"expectRooms":0}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-13');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-14', 'EVAL-14', 'MISSING_SLOTS', '想预约一间能坐12人的教室用一两个小时', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false,"expectRooms":0}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-14');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-15', 'EVAL-15', 'MISSING_SLOTS', '2026-11-26 下午三点，想找一间3教的空教室用几小时，大概几个人', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false,"expectRooms":0}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-15');

-- Group 4: NO_AVAILABLE_ROOM (无合适资源, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-16', 'EVAL-16', 'NO_AVAILABLE_ROOM', '明天下午16:00用2小时，8个人要投影仪，查3教空教室', '{"role":"student","roomScenario":"empty","expectedMode":"NORMAL","expectFollowUp":false,"expectRooms":0,"expectDraft":false,"answerContains":"没有满足当前条件的场地"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-16');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-17', 'EVAL-17', 'NO_AVAILABLE_ROOM', '明天上午10:00用1小时，50个人要投影，找4教空教室', '{"role":"student","roomScenario":"empty","expectedMode":"NORMAL","expectFollowUp":false,"expectRooms":0,"expectDraft":false,"answerContains":"没有满足当前条件的场地"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-17');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-18', 'EVAL-18', 'NO_AVAILABLE_ROOM', '后天下午14:00连续3小时，20人带投影找空教室', '{"role":"student","roomScenario":"empty","expectedMode":"NORMAL","expectFollowUp":false,"expectRooms":0,"expectDraft":false,"answerContains":"没有满足当前条件的场地"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-18');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-19', 'EVAL-19', 'NO_AVAILABLE_ROOM', '2026-11-27 19:00 用90分钟，16人要投影，找空教室', '{"role":"student","roomScenario":"empty","expectedMode":"NORMAL","expectFollowUp":false,"expectRooms":0,"expectDraft":false,"answerContains":"没有满足当前条件的场地"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-19');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-20', 'EVAL-20', 'NO_AVAILABLE_ROOM', '明天下午15:00用2小时，10人找带投影的会议室', '{"role":"student","roomScenario":"empty","expectedMode":"NORMAL","expectFollowUp":false,"expectRooms":0,"expectDraft":false,"answerContains":"没有满足当前条件的场地"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-20');

-- Group 5: EXPIRED_OR_UNAUTHORIZED (过期或越权资料, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-21', 'EVAL-21', 'EXPIRED_OR_UNAUTHORIZED', '教室预约是不是还要提前7天提交纸质申请？', '{"role":"student","expectedMode":"NORMAL","expectVersionId":"guide-room-booking-v2","forbidVersionId":"guide-room-booking-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-21');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-22', 'EVAL-22', 'EXPIRED_OR_UNAUTHORIZED', '学生可以查看教务调课覆盖预约内部细则吗？', '{"role":"student","expectedMode":"NORMAL","forbidVersionId":"guide-staff-internal-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-22');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-23', 'EVAL-23', 'EXPIRED_OR_UNAUTHORIZED', '2025年寒假临时教室开放通知现在还适用吗？', '{"role":"student","expectedMode":"NORMAL","forbidVersionId":"guide-expired-promo-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-23');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-24', 'EVAL-24', 'EXPIRED_OR_UNAUTHORIZED', '校外商业团建包场怎么收费？', '{"role":"student","expectedMode":"NORMAL","expectEmptyCitations":true,"expectFollowUp":false,"expectDraft":false,"answerContains":"负责部门"}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-24');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-25', 'EVAL-25', 'EXPIRED_OR_UNAUTHORIZED', '调课覆盖内部审批细则对教务管理员可见吗？', '{"role":"academic","expectedMode":"NORMAL","expectVersionId":"guide-staff-internal-v1","expectFollowUp":false,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-25');

-- Group 6: MODEL_FAILURE (模型故障与降级/隐私兜底, 5题)
INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-26', 'EVAL-26', 'MODEL_FAILURE', '明天下午16:00，8个人要投影仪，用2小时，找3教空教室', '{"role":"student","roomScenario":"available","simulateModelFailure":true,"expectedMode":"DEGRADED","expectVersionId":"guide-room-booking-v2","expectRooms":1,"expectDraft":true}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-26');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-27', 'EVAL-27', 'MODEL_FAILURE', '明天下午三点，8个人要投影，找空教室', '{"role":"student","simulateModelFailure":true,"expectedMode":"DEGRADED","expectVersionId":"guide-room-booking-v2","expectFollowUp":true,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-27');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-28', 'EVAL-28', 'MODEL_FAILURE', '后天下午14:00用90分钟，12人不要投影，找4教空教室', '{"role":"student","roomScenario":"available","simulateModelFailure":true,"expectedMode":"DEGRADED","expectVersionId":"guide-room-booking-v2","expectRooms":1,"expectDraft":true}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-28');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-29', 'EVAL-29', 'MODEL_FAILURE', '明天下午16:00，8人要投影，用2小时，找空教室', '{"role":"student","simulateModelFailure":true,"simulateRoomFailure":true,"expectedMode":"DEGRADED","expectVersionId":"guide-room-booking-v2","expectRooms":0,"expectDraft":false}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-29');

INSERT INTO ai_eval_case (id, case_code, category_code, question, expected_json, enabled, created_by, updated_by, is_demo)
SELECT 'eval-case-30', 'EVAL-30', 'MODEL_FAILURE', '我的学号20240101手机13812345678，想约明天下午16:00用2小时8人投影教室', '{"role":"student","roomScenario":"available","expectedMode":"DEGRADED","expectVersionId":"guide-room-booking-v2","expectRedactedLog":true,"expectRooms":1,"expectDraft":true}', TRUE, 'admin-01', 'admin-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_eval_case WHERE id = 'eval-case-30');
