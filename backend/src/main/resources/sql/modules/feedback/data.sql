-- Owner: feedback. Demo only; re-running preserves existing rows.
-- 演示账号：student-01 / student-02（提交）、logistics-01（后勤处理）

INSERT INTO fb_ticket (id, submitter_id, assignee_id, category_code, description, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-demo-01', 'student-01', NULL, 'DORM', 'D1 宿舍 101 的空调连续两晚不制冷，希望尽快检修。', 'SUBMITTED', 0, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket WHERE id = 'fb-demo-01');

INSERT INTO fb_ticket (id, submitter_id, assignee_id, category_code, description, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-demo-02', 'student-02', 'logistics-01', 'CANTEEN', '第二食堂一楼窗口餐具清洗不彻底，建议加强消毒。', 'ASSIGNED', 1, 'student-02', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket WHERE id = 'fb-demo-02');

INSERT INTO fb_ticket (id, submitter_id, assignee_id, category_code, description, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-demo-03', 'student-02', 'logistics-01', 'REPAIR', 'T3-204 投影仪无法开机，影响上课使用。', 'REPLIED', 2, 'student-02', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket WHERE id = 'fb-demo-03');

INSERT INTO fb_ticket (id, submitter_id, assignee_id, category_code, description, status, version, rating, rating_comment, rated_at, closed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-demo-04', 'student-01', 'operator-01', 'SERVICE', '教务大厅自助打印机排队较久，希望增加一台设备。', 'RATED', 3, 5, '回复及时，第二天就加了引导人员。', NOW(3), NOW(3), 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket WHERE id = 'fb-demo-04');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-01', 'fb-demo-01', 'student-01', 'SUBMIT', NULL, 'SUBMITTED', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-01');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-02', 'fb-demo-02', 'student-02', 'SUBMIT', NULL, 'SUBMITTED', NULL, 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-02');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-03', 'fb-demo-02', 'logistics-01', 'ASSIGN', 'SUBMITTED', 'ASSIGNED', '转食堂管理员核查', 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-03');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-04', 'fb-demo-03', 'student-02', 'SUBMIT', NULL, 'SUBMITTED', NULL, 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-04');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-05', 'fb-demo-03', 'logistics-01', 'ASSIGN', 'SUBMITTED', 'ASSIGNED', '指派维修班处理', 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-05');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-06', 'fb-demo-03', 'logistics-01', 'REPLY', 'ASSIGNED', 'REPLIED', '已更换投影仪电源模块，可正常开机。', 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-06');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-07', 'fb-demo-04', 'student-01', 'SUBMIT', NULL, 'SUBMITTED', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-07');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-08', 'fb-demo-04', 'operator-01', 'ASSIGN', 'SUBMITTED', 'ASSIGNED', NULL, 'operator-01', NOW(3), 'operator-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-08');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-09', 'fb-demo-04', 'operator-01', 'REPLY', 'ASSIGNED', 'REPLIED', '已安排高峰时段引导人员，并申请新增设备。', 'operator-01', NOW(3), 'operator-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-09');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-10', 'fb-demo-04', 'student-01', 'RATE', 'REPLIED', 'RATED', '评分 5：回复及时，第二天就加了引导人员。', 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-10');
INSERT INTO fb_ticket (id, submitter_id, assignee_id, category_code, description, status, version, closed_at, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-demo-05', 'student-01', 'logistics-01', 'DORM', '宿舍热水供应时段太短。', 'CLOSED', 2, NOW(3), 'student-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket WHERE id = 'fb-demo-05');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-11', 'fb-demo-05', 'student-01', 'SUBMIT', NULL, 'SUBMITTED', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-11');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-12', 'fb-demo-05', 'logistics-01', 'ASSIGN', 'SUBMITTED', 'ASSIGNED', NULL, 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-12');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-13', 'fb-demo-05', 'logistics-01', 'REPLY', 'ASSIGNED', 'REPLIED', '已将热水供应延长至 23:30。', 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-13');

INSERT INTO fb_ticket_action (id, ticket_id, actor_id, action_code, from_status, to_status, note, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'fb-act-demo-14', 'fb-demo-05', 'logistics-01', 'CLOSE', 'REPLIED', 'CLOSED', NULL, 'logistics-01', NOW(3), 'logistics-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM fb_ticket_action WHERE id = 'fb-act-demo-14');
