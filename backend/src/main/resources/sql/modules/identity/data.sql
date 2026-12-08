-- Demo only; re-running preserves existing rows.
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'student', 'student', '学生', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'student');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'teacher', 'teacher', '任课教师', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'teacher');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'counselor', 'counselor', '辅导员', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'counselor');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'academic', 'academic', '教务管理员', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'academic');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'logistics', 'logistics', '后勤管理员', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'logistics');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'technician', 'technician', '维修人员', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'technician');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'operator', 'operator', '资源与活动运营', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'operator');
INSERT INTO sys_role (id, role_code, role_name, is_demo)
SELECT 'admin', 'admin', '系统管理员', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 'admin');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'student-01', '20240101', '林予安', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'student-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'student-02', '20240102', '陈同学', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'student-02');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'teacher-01', 'T001', '周明', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'teacher-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'counselor-01', 'C001', '陈清', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'counselor-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'academic-01', 'A001', '方宁', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'academic-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'logistics-01', 'L001', '沈川', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'logistics-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'technician-01', 'W001', '郑远', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'technician-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'operator-01', 'O001', '顾言', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'operator-01');
INSERT INTO sys_account (id, account_no, display_name, password_hash, enabled, is_demo)
SELECT 'admin-01', 'S001', '许知行', NULL, FALSE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_account WHERE id = 'admin-01');
INSERT INTO sys_org_node (id, org_code, org_name, node_type, parent_id, is_demo)
SELECT 'college-demo', 'CS-DEMO', '计算机学院（演示）', 'COLLEGE', NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_org_node WHERE id = 'college-demo');
INSERT INTO sys_org_node (id, org_code, org_name, node_type, parent_id, is_demo)
SELECT 'class-demo', 'SE2401-DEMO', '软件2401（演示）', 'CLASS', 'college-demo', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_org_node WHERE id = 'class-demo');
INSERT INTO sys_class_member (id, account_id, org_id, member_role, is_demo)
SELECT 'member-student-01', 'student-01', 'class-demo', 'student', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_class_member WHERE id = 'member-student-01');
INSERT INTO sys_class_member (id, account_id, org_id, member_role, is_demo)
SELECT 'member-student-02', 'student-02', 'class-demo', 'student', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_class_member WHERE id = 'member-student-02');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-student-01', 'student-01', 'student', 'SELF', 'student-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-student-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-student-02', 'student-02', 'student', 'SELF', 'student-02', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-student-02');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-teacher-01', 'teacher-01', 'teacher', 'SELF', 'teacher-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-teacher-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-counselor-01', 'counselor-01', 'counselor', 'CLASS', 'class-demo', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-counselor-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-academic-01', 'academic-01', 'academic', 'COLLEGE', 'college-demo', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-academic-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-logistics-01', 'logistics-01', 'logistics', 'BUILDING', 'T3', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-logistics-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-technician-01', 'technician-01', 'technician', 'BUILDING', 'T3', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-technician-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-operator-01', 'operator-01', 'operator', 'BUILDING', 'T3', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-operator-01');
INSERT INTO sys_role_grant (id, account_id, role_id, scope_type, scope_id, is_demo)
SELECT 'grant-admin-01', 'admin-01', 'admin', 'ALL', '*', TRUE
WHERE NOT EXISTS (SELECT 1 FROM sys_role_grant WHERE id = 'grant-admin-01');
