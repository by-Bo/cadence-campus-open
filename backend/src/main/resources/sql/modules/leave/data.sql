-- Owner: leave. Demo only; re-running preserves existing rows.
-- 演示账号：student-01 / student-02 / counselor-01（见 sql/modules/identity/data.sql）

INSERT INTO leave_request (id, student_id, approver_id, starts_at, ends_at, reason, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-demo-01', 'student-01', 'counselor-01', CAST(CONCAT(CAST(CURRENT_DATE AS DATE), ' 08:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE AS DATE), ' 18:00:00') AS DATETIME(3)),
       '发热就诊，需请假一天', 'PENDING', 0, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_request WHERE id = 'leave-demo-01');

INSERT INTO leave_request (id, student_id, approver_id, starts_at, ends_at, reason, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-demo-02', 'student-02', 'counselor-01', CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '1' DAY AS DATE), ' 08:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '2' DAY AS DATE), ' 18:00:00') AS DATETIME(3)),
       '参加省级程序设计竞赛', 'APPROVED', 1, 'student-02', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_request WHERE id = 'leave-demo-02');

INSERT INTO leave_request (id, student_id, approver_id, starts_at, ends_at, reason, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-demo-03', 'student-01', 'counselor-01', CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '2' DAY AS DATE), ' 08:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '2' DAY AS DATE), ' 18:00:00') AS DATETIME(3)),
       '家中有事返校办理', 'APPROVED', 1, 'student-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_request WHERE id = 'leave-demo-03');

INSERT INTO leave_request (id, student_id, approver_id, starts_at, ends_at, reason, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-demo-04', 'student-02', 'counselor-01', CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '5' DAY AS DATE), ' 08:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '5' DAY AS DATE), ' 12:00:00') AS DATETIME(3)),
       '校医院复诊', 'CLOSED', 2, 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_request WHERE id = 'leave-demo-04');

INSERT INTO leave_request (id, student_id, approver_id, starts_at, ends_at, reason, status, version, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-demo-05', 'student-01', 'counselor-01', CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '3' DAY AS DATE), ' 08:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '3' DAY AS DATE), ' 18:00:00') AS DATETIME(3)),
       '外出参加考试', 'REJECTED', 1, 'student-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_request WHERE id = 'leave-demo-05');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-01', 'leave-demo-01', 'student-01', 'SUBMIT', NULL, 'PENDING', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-01');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-02', 'leave-demo-02', 'student-02', 'SUBMIT', NULL, 'PENDING', NULL, 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-02');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-03', 'leave-demo-02', 'counselor-01', 'APPROVE', 'PENDING', 'APPROVED', '同意，注意安全', 'counselor-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-03');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-04', 'leave-demo-03', 'student-01', 'SUBMIT', NULL, 'PENDING', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-04');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-05', 'leave-demo-03', 'counselor-01', 'APPROVE', 'PENDING', 'APPROVED', NULL, 'counselor-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-05');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-06', 'leave-demo-04', 'student-02', 'SUBMIT', NULL, 'PENDING', NULL, 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-06');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-07', 'leave-demo-04', 'counselor-01', 'APPROVE', 'PENDING', 'APPROVED', NULL, 'counselor-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-07');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-08', 'leave-demo-04', 'student-02', 'CLOSE_REQUEST', 'APPROVED', 'CLOSE_PENDING', '已返校', 'student-02', NOW(3), 'student-02', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-08');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-09', 'leave-demo-04', 'counselor-01', 'CLOSE_CONFIRM', 'CLOSE_PENDING', 'CLOSED', NULL, 'counselor-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-09');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-10', 'leave-demo-05', 'student-01', 'SUBMIT', NULL, 'PENDING', NULL, 'student-01', NOW(3), 'student-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-10');

INSERT INTO leave_action (id, leave_id, actor_id, action_code, from_status, to_status, reason, created_by, created_at, updated_by, updated_at, is_demo)
SELECT 'leave-act-demo-11', 'leave-demo-05', 'counselor-01', 'REJECT', 'PENDING', 'REJECTED', '该时段有必修课考核', 'counselor-01', NOW(3), 'counselor-01', NOW(3), TRUE
WHERE NOT EXISTS (SELECT 1 FROM leave_action WHERE id = 'leave-act-demo-11');
