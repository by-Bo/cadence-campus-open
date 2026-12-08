-- Owner: analytics（可选本地演示用跨域事实）
-- 说明：analytics 自身不存业务事实，本文件只是给 A36 统计页准备一组可手算的演示事实，
-- 涉及 reservation / repair / ai 三个域的表，仅供本地演示与复算，不属于 analytics 的持久化模型。
-- 集成时若 B/D/AI 已交付各自演示数据，可不执行本文件；IDs 统一带 an- 前缀以避免冲突。
-- 执行顺序：root schema.sql + data.sql 之后。

-- ---------------- 开放规则（res_open_rule）：周一至周五 08:00–12:00、13:00–18:00，各 300+300 分钟
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-101-am', 'res-T3-101', 1, 480, 720, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-101-am');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-101-pm', 'res-T3-101', 1, 780, 1080, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-101-pm');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-102-am', 'res-T3-102', 2, 480, 720, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-102-am');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-102-pm', 'res-T3-102', 2, 780, 1080, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-102-pm');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-103-am', 'res-T3-103', 3, 480, 720, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-103-am');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-103-pm', 'res-T3-103', 3, 780, 1080, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-103-pm');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-104-am', 'res-T3-104', 4, 480, 720, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-104-am');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-104-pm', 'res-T3-104', 4, 780, 1080, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-104-pm');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-105-am', 'res-T3-105', 5, 480, 720, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-105-am');
INSERT INTO res_open_rule (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT 'an-rule-t3-105-pm', 'res-T3-105', 5, 780, 1080, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_open_rule WHERE id = 'an-rule-t3-105-pm');

-- ---------------- 预约事实（res_reservation）：过去 7 天内 6 条，占用 60–120 分钟不等
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-01', 'student-01', 'res-T3-101', 'AN2026001', DATE_SUB(CURDATE(), INTERVAL 3 DAY), 480, 600, 6, TRUE, '小组课程讨论', 'completed', 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '08:05:00'), TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-01');
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-02', 'student-02', 'res-T3-101', 'AN2026002', DATE_SUB(CURDATE(), INTERVAL 3 DAY), 780, 900, 4, FALSE, '社团例会', 'completed', 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '13:03:00'), TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-02');
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-03', 'student-01', 'res-T3-102', 'AN2026003', DATE_SUB(CURDATE(), INTERVAL 2 DAY), 480, 600, 8, TRUE, '课程答疑', 'completed', 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:02:00'), TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-03');
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-04', 'student-02', 'res-T3-103', 'AN2026004', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 480, 540, 3, FALSE, '项目评审', 'no_show', 1, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-04');
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-05', 'student-01', 'res-T3-104', 'AN2026005', CURDATE(), 780, 900, 5, TRUE, '实验准备', 'confirmed', 1, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-05');
INSERT INTO res_reservation (id, account_id, resource_id, biz_no, biz_date, start_minute, end_minute, people, projector, purpose, status, version, checked_at, is_demo)
SELECT 'an-res-06', 'student-02', 'res-T3-105', 'AN2026006', CURDATE(), 480, 570, 2, FALSE, '面试场地', 'pending', 0, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_reservation WHERE id = 'an-res-06');

-- ---------------- 维修事实（repair_order）：5 单，2 单已完成；T3-204 同类故障 3 起触发预警
INSERT INTO repair_order (id, reporter_id, space_id, technician_id, category_code, description, status, version, accepted_at, completed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'an-rep-01', 'student-01', 'T3-204', 'technician-01', 'PROJECTOR', '投影仪无法开机', 'completed', 2,
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '12:30:00'), 'student-01', NOW(3), 'technician-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM repair_order WHERE id = 'an-rep-01');
INSERT INTO repair_order (id, reporter_id, space_id, technician_id, category_code, description, status, version, accepted_at, completed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'an-rep-02', 'student-02', 'T3-204', NULL, 'PROJECTOR', '投影画面偏色', 'completed', 2,
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '16:00:00'), 'student-02', NOW(3), 'technician-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM repair_order WHERE id = 'an-rep-02');
INSERT INTO repair_order (id, reporter_id, space_id, technician_id, category_code, description, status, version, accepted_at, completed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'an-rep-03', 'student-01', 'T3-204', NULL, 'PROJECTOR', '投影仪风扇异响', 'pending', 0, NULL, NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM repair_order WHERE id = 'an-rep-03');
INSERT INTO repair_order (id, reporter_id, space_id, technician_id, category_code, description, status, version, accepted_at, completed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'an-rep-04', 'student-02', 'T3-101', NULL, 'FURNITURE', '课桌桌面破损', 'processing', 1,
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '14:00:00'), NULL, 'student-02', NOW(3), 'technician-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM repair_order WHERE id = 'an-rep-04');
INSERT INTO repair_order (id, reporter_id, space_id, technician_id, category_code, description, status, version, accepted_at, completed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'an-rep-05', 'student-01', 'T3-206', NULL, 'NETWORK', '无线网络信号弱', 'processing', 1,
       TIMESTAMP(CURDATE(), '08:40:00'), NULL, 'student-01', NOW(3), 'technician-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM repair_order WHERE id = 'an-rep-05');

-- ---------------- 问答事实（ai_qa_log + ai_qa_feedback）：4 次评价，2 次未解决
INSERT INTO ai_qa_log (id, account_id, session_id, question_redacted, answer_redacted, mode, is_demo)
SELECT 'an-qa-01', 'student-01', 'an-session-01', '怎么申请补办学生证？', '请在 M38 提交补办申请并等待审核。', 'GUIDE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_log WHERE id = 'an-qa-01');
INSERT INTO ai_qa_log (id, account_id, session_id, question_redacted, answer_redacted, mode, is_demo)
SELECT 'an-qa-02', 'student-02', 'an-session-02', '宿舍报修多久能上门？', '后勤一般在 24 小时内响应。', 'GUIDE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_log WHERE id = 'an-qa-02');
INSERT INTO ai_qa_log (id, account_id, session_id, question_redacted, answer_redacted, mode, is_demo)
SELECT 'an-qa-03', 'student-01', 'an-session-03', '转专业需要满足什么条件？', '请参考教务文件，具体以学院答复为准。', 'GUIDE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_log WHERE id = 'an-qa-03');
INSERT INTO ai_qa_log (id, account_id, session_id, question_redacted, answer_redacted, mode, is_demo)
SELECT 'an-qa-04', 'student-02', 'an-session-04', '图书馆开放到几点？', '工作日 22:00 闭馆。', 'GUIDE', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_log WHERE id = 'an-qa-04');

INSERT INTO ai_qa_feedback (id, qa_id, account_id, rating, comment_redacted, is_demo)
SELECT 'an-qf-01', 'an-qa-01', 'student-01', 'helpful', '回答清楚', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_feedback WHERE id = 'an-qf-01');
INSERT INTO ai_qa_feedback (id, qa_id, account_id, rating, comment_redacted, is_demo)
SELECT 'an-qf-02', 'an-qa-02', 'student-02', 'unresolved', '没有给出具体时限', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_feedback WHERE id = 'an-qf-02');
INSERT INTO ai_qa_feedback (id, qa_id, account_id, rating, comment_redacted, is_demo)
SELECT 'an-qf-03', 'an-qa-03', 'student-01', 'unresolved', '答案太笼统', TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_feedback WHERE id = 'an-qf-03');
INSERT INTO ai_qa_feedback (id, qa_id, account_id, rating, comment_redacted, is_demo)
SELECT 'an-qf-04', 'an-qa-04', 'student-02', 'helpful', NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM ai_qa_feedback WHERE id = 'an-qf-04');
