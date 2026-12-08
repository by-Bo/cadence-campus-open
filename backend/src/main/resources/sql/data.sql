-- MySQL 8. Generated from sql/modules; edit module sources and reassemble.
-- Development/test only. Demo identities are disabled until provisioned.
-- Module: identity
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

-- Module: space
-- Demo only; re-running preserves existing rows.
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'campus-demo', 'campus-demo', '校园（演示）', 'CAMPUS', NULL, NULL, NULL, NULL, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'campus-demo');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3', 'T3', '第三教学楼', 'BUILDING', 'campus-demo', 'T3', NULL, NULL, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4', 'T4', '第四教学楼', 'BUILDING', 'campus-demo', 'T4', NULL, NULL, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-101', 'T3-101', 'T3 101', 'ROOM', 'T3', 'T3', 1, '101', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-101');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-102', 'T3-102', 'T3 102', 'ROOM', 'T3', 'T3', 1, '102', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-102');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-103', 'T3-103', 'T3 103', 'ROOM', 'T3', 'T3', 1, '103', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-103');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-104', 'T3-104', 'T3 104', 'ROOM', 'T3', 'T3', 1, '104', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-104');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-105', 'T3-105', 'T3 105', 'ROOM', 'T3', 'T3', 1, '105', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-105');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-106', 'T3-106', 'T3 106', 'ROOM', 'T3', 'T3', 1, '106', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-106');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-107', 'T3-107', 'T3 107', 'ROOM', 'T3', 'T3', 1, '107', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-107');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-108', 'T3-108', 'T3 108', 'ROOM', 'T3', 'T3', 1, '108', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-108');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-109', 'T3-109', 'T3 109', 'ROOM', 'T3', 'T3', 1, '109', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-109');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-110', 'T3-110', 'T3 110', 'ROOM', 'T3', 'T3', 1, '110', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-110');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-111', 'T3-111', 'T3 111', 'ROOM', 'T3', 'T3', 1, '111', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-111');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-112', 'T3-112', 'T3 112', 'ROOM', 'T3', 'T3', 1, '112', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-112');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-113', 'T3-113', 'T3 113', 'ROOM', 'T3', 'T3', 1, '113', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-113');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-114', 'T3-114', 'T3 114', 'ROOM', 'T3', 'T3', 1, '114', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-114');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-115', 'T3-115', 'T3 115', 'ROOM', 'T3', 'T3', 1, '115', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-115');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-116', 'T3-116', 'T3 116', 'ROOM', 'T3', 'T3', 1, '116', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-116');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-117', 'T3-117', 'T3 117', 'ROOM', 'T3', 'T3', 1, '117', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-117');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-118', 'T3-118', 'T3 118', 'ROOM', 'T3', 'T3', 1, '118', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-118');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-119', 'T3-119', 'T3 119', 'ROOM', 'T3', 'T3', 1, '119', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-119');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-201', 'T3-201', 'T3 201', 'ROOM', 'T3', 'T3', 2, '201', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-201');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-202', 'T3-202', 'T3 202', 'ROOM', 'T3', 'T3', 2, '202', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-202');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-203', 'T3-203', 'T3 203', 'ROOM', 'T3', 'T3', 2, '203', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-203');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-204', 'T3-204', 'T3 204', 'ROOM', 'T3', 'T3', 2, '204', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-204');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-205', 'T3-205', 'T3 205', 'ROOM', 'T3', 'T3', 2, '205', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-205');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-206', 'T3-206', 'T3 206', 'ROOM', 'T3', 'T3', 2, '206', 16, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-206');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-207', 'T3-207', 'T3 207', 'ROOM', 'T3', 'T3', 2, '207', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-207');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-208', 'T3-208', 'T3 208', 'ROOM', 'T3', 'T3', 2, '208', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-208');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-209', 'T3-209', 'T3 209', 'ROOM', 'T3', 'T3', 2, '209', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-209');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-210', 'T3-210', 'T3 210', 'ROOM', 'T3', 'T3', 2, '210', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-210');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-211', 'T3-211', 'T3 211', 'ROOM', 'T3', 'T3', 2, '211', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-211');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-212', 'T3-212', 'T3 212', 'ROOM', 'T3', 'T3', 2, '212', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-212');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-213', 'T3-213', 'T3 213', 'ROOM', 'T3', 'T3', 2, '213', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-213');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-214', 'T3-214', 'T3 214', 'ROOM', 'T3', 'T3', 2, '214', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-214');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-215', 'T3-215', 'T3 215', 'ROOM', 'T3', 'T3', 2, '215', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-215');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-216', 'T3-216', 'T3 216', 'ROOM', 'T3', 'T3', 2, '216', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-216');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-217', 'T3-217', 'T3 217', 'ROOM', 'T3', 'T3', 2, '217', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-217');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-218', 'T3-218', 'T3 218', 'ROOM', 'T3', 'T3', 2, '218', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-218');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-219', 'T3-219', 'T3 219', 'ROOM', 'T3', 'T3', 2, '219', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-219');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-301', 'T3-301', 'T3 301', 'ROOM', 'T3', 'T3', 3, '301', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-301');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-302', 'T3-302', 'T3 302', 'ROOM', 'T3', 'T3', 3, '302', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-302');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-303', 'T3-303', 'T3 303', 'ROOM', 'T3', 'T3', 3, '303', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-303');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-304', 'T3-304', 'T3 304', 'ROOM', 'T3', 'T3', 3, '304', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-304');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-305', 'T3-305', 'T3 305', 'ROOM', 'T3', 'T3', 3, '305', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-305');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-306', 'T3-306', 'T3 306', 'ROOM', 'T3', 'T3', 3, '306', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-306');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-307', 'T3-307', 'T3 307', 'ROOM', 'T3', 'T3', 3, '307', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-307');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-308', 'T3-308', 'T3 308', 'ROOM', 'T3', 'T3', 3, '308', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-308');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-309', 'T3-309', 'T3 309', 'ROOM', 'T3', 'T3', 3, '309', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-309');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-310', 'T3-310', 'T3 310', 'ROOM', 'T3', 'T3', 3, '310', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-310');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-311', 'T3-311', 'T3 311', 'ROOM', 'T3', 'T3', 3, '311', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-311');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-312', 'T3-312', 'T3 312', 'ROOM', 'T3', 'T3', 3, '312', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-312');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-313', 'T3-313', 'T3 313', 'ROOM', 'T3', 'T3', 3, '313', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-313');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-314', 'T3-314', 'T3 314', 'ROOM', 'T3', 'T3', 3, '314', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-314');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-315', 'T3-315', 'T3 315', 'ROOM', 'T3', 'T3', 3, '315', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-315');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-316', 'T3-316', 'T3 316', 'ROOM', 'T3', 'T3', 3, '316', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-316');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-317', 'T3-317', 'T3 317', 'ROOM', 'T3', 'T3', 3, '317', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-317');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-318', 'T3-318', 'T3 318', 'ROOM', 'T3', 'T3', 3, '318', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-318');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-319', 'T3-319', 'T3 319', 'ROOM', 'T3', 'T3', 3, '319', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-319');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-401', 'T3-401', 'T3 401', 'ROOM', 'T3', 'T3', 4, '401', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-401');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-402', 'T3-402', 'T3 402', 'ROOM', 'T3', 'T3', 4, '402', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-402');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-403', 'T3-403', 'T3 403', 'ROOM', 'T3', 'T3', 4, '403', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-403');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-404', 'T3-404', 'T3 404', 'ROOM', 'T3', 'T3', 4, '404', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-404');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-405', 'T3-405', 'T3 405', 'ROOM', 'T3', 'T3', 4, '405', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-405');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-406', 'T3-406', 'T3 406', 'ROOM', 'T3', 'T3', 4, '406', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-406');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-407', 'T3-407', 'T3 407', 'ROOM', 'T3', 'T3', 4, '407', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-407');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-408', 'T3-408', 'T3 408', 'ROOM', 'T3', 'T3', 4, '408', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-408');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-409', 'T3-409', 'T3 409', 'ROOM', 'T3', 'T3', 4, '409', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-409');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-410', 'T3-410', 'T3 410', 'ROOM', 'T3', 'T3', 4, '410', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-410');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-411', 'T3-411', 'T3 411', 'ROOM', 'T3', 'T3', 4, '411', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-411');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-412', 'T3-412', 'T3 412', 'ROOM', 'T3', 'T3', 4, '412', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-412');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-413', 'T3-413', 'T3 413', 'ROOM', 'T3', 'T3', 4, '413', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-413');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-414', 'T3-414', 'T3 414', 'ROOM', 'T3', 'T3', 4, '414', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-414');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-415', 'T3-415', 'T3 415', 'ROOM', 'T3', 'T3', 4, '415', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-415');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-416', 'T3-416', 'T3 416', 'ROOM', 'T3', 'T3', 4, '416', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-416');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-417', 'T3-417', 'T3 417', 'ROOM', 'T3', 'T3', 4, '417', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-417');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-418', 'T3-418', 'T3 418', 'ROOM', 'T3', 'T3', 4, '418', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-418');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-419', 'T3-419', 'T3 419', 'ROOM', 'T3', 'T3', 4, '419', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-419');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-501', 'T3-501', 'T3 501', 'ROOM', 'T3', 'T3', 5, '501', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-501');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-502', 'T3-502', 'T3 502', 'ROOM', 'T3', 'T3', 5, '502', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-502');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-503', 'T3-503', 'T3 503', 'ROOM', 'T3', 'T3', 5, '503', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-503');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-504', 'T3-504', 'T3 504', 'ROOM', 'T3', 'T3', 5, '504', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-504');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-505', 'T3-505', 'T3 505', 'ROOM', 'T3', 'T3', 5, '505', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-505');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-506', 'T3-506', 'T3 506', 'ROOM', 'T3', 'T3', 5, '506', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-506');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-507', 'T3-507', 'T3 507', 'ROOM', 'T3', 'T3', 5, '507', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-507');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-508', 'T3-508', 'T3 508', 'ROOM', 'T3', 'T3', 5, '508', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-508');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-509', 'T3-509', 'T3 509', 'ROOM', 'T3', 'T3', 5, '509', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-509');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-510', 'T3-510', 'T3 510', 'ROOM', 'T3', 'T3', 5, '510', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-510');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-511', 'T3-511', 'T3 511', 'ROOM', 'T3', 'T3', 5, '511', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-511');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-512', 'T3-512', 'T3 512', 'ROOM', 'T3', 'T3', 5, '512', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-512');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-513', 'T3-513', 'T3 513', 'ROOM', 'T3', 'T3', 5, '513', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-513');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-514', 'T3-514', 'T3 514', 'ROOM', 'T3', 'T3', 5, '514', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-514');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-515', 'T3-515', 'T3 515', 'ROOM', 'T3', 'T3', 5, '515', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-515');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-516', 'T3-516', 'T3 516', 'ROOM', 'T3', 'T3', 5, '516', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-516');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-517', 'T3-517', 'T3 517', 'ROOM', 'T3', 'T3', 5, '517', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-517');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-518', 'T3-518', 'T3 518', 'ROOM', 'T3', 'T3', 5, '518', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-518');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-519', 'T3-519', 'T3 519', 'ROOM', 'T3', 'T3', 5, '519', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-519');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-601', 'T3-601', 'T3 601', 'ROOM', 'T3', 'T3', 6, '601', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-601');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-602', 'T3-602', 'T3 602', 'ROOM', 'T3', 'T3', 6, '602', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-602');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-603', 'T3-603', 'T3 603', 'ROOM', 'T3', 'T3', 6, '603', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-603');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-604', 'T3-604', 'T3 604', 'ROOM', 'T3', 'T3', 6, '604', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-604');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-605', 'T3-605', 'T3 605', 'ROOM', 'T3', 'T3', 6, '605', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-605');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-606', 'T3-606', 'T3 606', 'ROOM', 'T3', 'T3', 6, '606', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-606');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-607', 'T3-607', 'T3 607', 'ROOM', 'T3', 'T3', 6, '607', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-607');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-608', 'T3-608', 'T3 608', 'ROOM', 'T3', 'T3', 6, '608', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-608');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-609', 'T3-609', 'T3 609', 'ROOM', 'T3', 'T3', 6, '609', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-609');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-610', 'T3-610', 'T3 610', 'ROOM', 'T3', 'T3', 6, '610', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-610');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-611', 'T3-611', 'T3 611', 'ROOM', 'T3', 'T3', 6, '611', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-611');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-612', 'T3-612', 'T3 612', 'ROOM', 'T3', 'T3', 6, '612', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-612');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-613', 'T3-613', 'T3 613', 'ROOM', 'T3', 'T3', 6, '613', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-613');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-614', 'T3-614', 'T3 614', 'ROOM', 'T3', 'T3', 6, '614', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-614');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-615', 'T3-615', 'T3 615', 'ROOM', 'T3', 'T3', 6, '615', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-615');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-616', 'T3-616', 'T3 616', 'ROOM', 'T3', 'T3', 6, '616', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-616');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-617', 'T3-617', 'T3 617', 'ROOM', 'T3', 'T3', 6, '617', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-617');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-618', 'T3-618', 'T3 618', 'ROOM', 'T3', 'T3', 6, '618', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-618');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T3-619', 'T3-619', 'T3 619', 'ROOM', 'T3', 'T3', 6, '619', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T3-619');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-101', 'T4-101', 'T4 101', 'ROOM', 'T4', 'T4', 1, '101', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-101');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-102', 'T4-102', 'T4 102', 'ROOM', 'T4', 'T4', 1, '102', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-102');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-103', 'T4-103', 'T4 103', 'ROOM', 'T4', 'T4', 1, '103', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-103');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-104', 'T4-104', 'T4 104', 'ROOM', 'T4', 'T4', 1, '104', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-104');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-105', 'T4-105', 'T4 105', 'ROOM', 'T4', 'T4', 1, '105', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-105');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-106', 'T4-106', 'T4 106', 'ROOM', 'T4', 'T4', 1, '106', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-106');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-107', 'T4-107', 'T4 107', 'ROOM', 'T4', 'T4', 1, '107', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-107');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-108', 'T4-108', 'T4 108', 'ROOM', 'T4', 'T4', 1, '108', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-108');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-109', 'T4-109', 'T4 109', 'ROOM', 'T4', 'T4', 1, '109', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-109');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-110', 'T4-110', 'T4 110', 'ROOM', 'T4', 'T4', 1, '110', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-110');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-111', 'T4-111', 'T4 111', 'ROOM', 'T4', 'T4', 1, '111', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-111');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-112', 'T4-112', 'T4 112', 'ROOM', 'T4', 'T4', 1, '112', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-112');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-113', 'T4-113', 'T4 113', 'ROOM', 'T4', 'T4', 1, '113', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-113');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-114', 'T4-114', 'T4 114', 'ROOM', 'T4', 'T4', 1, '114', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-114');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-115', 'T4-115', 'T4 115', 'ROOM', 'T4', 'T4', 1, '115', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-115');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-116', 'T4-116', 'T4 116', 'ROOM', 'T4', 'T4', 1, '116', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-116');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-117', 'T4-117', 'T4 117', 'ROOM', 'T4', 'T4', 1, '117', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-117');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-118', 'T4-118', 'T4 118', 'ROOM', 'T4', 'T4', 1, '118', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-118');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-119', 'T4-119', 'T4 119', 'ROOM', 'T4', 'T4', 1, '119', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-119');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-201', 'T4-201', 'T4 201', 'ROOM', 'T4', 'T4', 2, '201', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-201');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-202', 'T4-202', 'T4 202', 'ROOM', 'T4', 'T4', 2, '202', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-202');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-203', 'T4-203', 'T4 203', 'ROOM', 'T4', 'T4', 2, '203', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-203');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-204', 'T4-204', 'T4 204', 'ROOM', 'T4', 'T4', 2, '204', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-204');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-205', 'T4-205', 'T4 205', 'ROOM', 'T4', 'T4', 2, '205', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-205');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-206', 'T4-206', 'T4 206', 'ROOM', 'T4', 'T4', 2, '206', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-206');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-207', 'T4-207', 'T4 207', 'ROOM', 'T4', 'T4', 2, '207', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-207');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-208', 'T4-208', 'T4 208', 'ROOM', 'T4', 'T4', 2, '208', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-208');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-209', 'T4-209', 'T4 209', 'ROOM', 'T4', 'T4', 2, '209', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-209');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-210', 'T4-210', 'T4 210', 'ROOM', 'T4', 'T4', 2, '210', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-210');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-211', 'T4-211', 'T4 211', 'ROOM', 'T4', 'T4', 2, '211', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-211');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-212', 'T4-212', 'T4 212', 'ROOM', 'T4', 'T4', 2, '212', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-212');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-213', 'T4-213', 'T4 213', 'ROOM', 'T4', 'T4', 2, '213', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-213');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-214', 'T4-214', 'T4 214', 'ROOM', 'T4', 'T4', 2, '214', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-214');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-215', 'T4-215', 'T4 215', 'ROOM', 'T4', 'T4', 2, '215', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-215');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-216', 'T4-216', 'T4 216', 'ROOM', 'T4', 'T4', 2, '216', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-216');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-217', 'T4-217', 'T4 217', 'ROOM', 'T4', 'T4', 2, '217', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-217');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-218', 'T4-218', 'T4 218', 'ROOM', 'T4', 'T4', 2, '218', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-218');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-219', 'T4-219', 'T4 219', 'ROOM', 'T4', 'T4', 2, '219', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-219');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-301', 'T4-301', 'T4 301', 'ROOM', 'T4', 'T4', 3, '301', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-301');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-302', 'T4-302', 'T4 302', 'ROOM', 'T4', 'T4', 3, '302', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-302');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-303', 'T4-303', 'T4 303', 'ROOM', 'T4', 'T4', 3, '303', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-303');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-304', 'T4-304', 'T4 304', 'ROOM', 'T4', 'T4', 3, '304', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-304');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-305', 'T4-305', 'T4 305', 'ROOM', 'T4', 'T4', 3, '305', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-305');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-306', 'T4-306', 'T4 306', 'ROOM', 'T4', 'T4', 3, '306', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-306');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-307', 'T4-307', 'T4 307', 'ROOM', 'T4', 'T4', 3, '307', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-307');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-308', 'T4-308', 'T4 308', 'ROOM', 'T4', 'T4', 3, '308', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-308');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-309', 'T4-309', 'T4 309', 'ROOM', 'T4', 'T4', 3, '309', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-309');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-310', 'T4-310', 'T4 310', 'ROOM', 'T4', 'T4', 3, '310', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-310');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-311', 'T4-311', 'T4 311', 'ROOM', 'T4', 'T4', 3, '311', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-311');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-312', 'T4-312', 'T4 312', 'ROOM', 'T4', 'T4', 3, '312', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-312');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-313', 'T4-313', 'T4 313', 'ROOM', 'T4', 'T4', 3, '313', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-313');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-314', 'T4-314', 'T4 314', 'ROOM', 'T4', 'T4', 3, '314', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-314');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-315', 'T4-315', 'T4 315', 'ROOM', 'T4', 'T4', 3, '315', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-315');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-316', 'T4-316', 'T4 316', 'ROOM', 'T4', 'T4', 3, '316', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-316');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-317', 'T4-317', 'T4 317', 'ROOM', 'T4', 'T4', 3, '317', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-317');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-318', 'T4-318', 'T4 318', 'ROOM', 'T4', 'T4', 3, '318', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-318');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-319', 'T4-319', 'T4 319', 'ROOM', 'T4', 'T4', 3, '319', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-319');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-401', 'T4-401', 'T4 401', 'ROOM', 'T4', 'T4', 4, '401', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-401');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-402', 'T4-402', 'T4 402', 'ROOM', 'T4', 'T4', 4, '402', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-402');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-403', 'T4-403', 'T4 403', 'ROOM', 'T4', 'T4', 4, '403', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-403');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-404', 'T4-404', 'T4 404', 'ROOM', 'T4', 'T4', 4, '404', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-404');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-405', 'T4-405', 'T4 405', 'ROOM', 'T4', 'T4', 4, '405', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-405');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-406', 'T4-406', 'T4 406', 'ROOM', 'T4', 'T4', 4, '406', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-406');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-407', 'T4-407', 'T4 407', 'ROOM', 'T4', 'T4', 4, '407', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-407');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-408', 'T4-408', 'T4 408', 'ROOM', 'T4', 'T4', 4, '408', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-408');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-409', 'T4-409', 'T4 409', 'ROOM', 'T4', 'T4', 4, '409', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-409');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-410', 'T4-410', 'T4 410', 'ROOM', 'T4', 'T4', 4, '410', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-410');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-411', 'T4-411', 'T4 411', 'ROOM', 'T4', 'T4', 4, '411', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-411');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-412', 'T4-412', 'T4 412', 'ROOM', 'T4', 'T4', 4, '412', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-412');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-413', 'T4-413', 'T4 413', 'ROOM', 'T4', 'T4', 4, '413', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-413');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-414', 'T4-414', 'T4 414', 'ROOM', 'T4', 'T4', 4, '414', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-414');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-415', 'T4-415', 'T4 415', 'ROOM', 'T4', 'T4', 4, '415', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-415');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-416', 'T4-416', 'T4 416', 'ROOM', 'T4', 'T4', 4, '416', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-416');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-417', 'T4-417', 'T4 417', 'ROOM', 'T4', 'T4', 4, '417', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-417');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-418', 'T4-418', 'T4 418', 'ROOM', 'T4', 'T4', 4, '418', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-418');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-419', 'T4-419', 'T4 419', 'ROOM', 'T4', 'T4', 4, '419', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-419');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-501', 'T4-501', 'T4 501', 'ROOM', 'T4', 'T4', 5, '501', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-501');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-502', 'T4-502', 'T4 502', 'ROOM', 'T4', 'T4', 5, '502', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-502');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-503', 'T4-503', 'T4 503', 'ROOM', 'T4', 'T4', 5, '503', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-503');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-504', 'T4-504', 'T4 504', 'ROOM', 'T4', 'T4', 5, '504', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-504');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-505', 'T4-505', 'T4 505', 'ROOM', 'T4', 'T4', 5, '505', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-505');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-506', 'T4-506', 'T4 506', 'ROOM', 'T4', 'T4', 5, '506', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-506');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-507', 'T4-507', 'T4 507', 'ROOM', 'T4', 'T4', 5, '507', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-507');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-508', 'T4-508', 'T4 508', 'ROOM', 'T4', 'T4', 5, '508', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-508');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-509', 'T4-509', 'T4 509', 'ROOM', 'T4', 'T4', 5, '509', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-509');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-510', 'T4-510', 'T4 510', 'ROOM', 'T4', 'T4', 5, '510', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-510');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-511', 'T4-511', 'T4 511', 'ROOM', 'T4', 'T4', 5, '511', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-511');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-512', 'T4-512', 'T4 512', 'ROOM', 'T4', 'T4', 5, '512', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-512');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-513', 'T4-513', 'T4 513', 'ROOM', 'T4', 'T4', 5, '513', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-513');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-514', 'T4-514', 'T4 514', 'ROOM', 'T4', 'T4', 5, '514', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-514');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-515', 'T4-515', 'T4 515', 'ROOM', 'T4', 'T4', 5, '515', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-515');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-516', 'T4-516', 'T4 516', 'ROOM', 'T4', 'T4', 5, '516', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-516');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-517', 'T4-517', 'T4 517', 'ROOM', 'T4', 'T4', 5, '517', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-517');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-518', 'T4-518', 'T4 518', 'ROOM', 'T4', 'T4', 5, '518', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-518');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-519', 'T4-519', 'T4 519', 'ROOM', 'T4', 'T4', 5, '519', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-519');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-601', 'T4-601', 'T4 601', 'ROOM', 'T4', 'T4', 6, '601', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-601');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-602', 'T4-602', 'T4 602', 'ROOM', 'T4', 'T4', 6, '602', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-602');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-603', 'T4-603', 'T4 603', 'ROOM', 'T4', 'T4', 6, '603', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-603');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-604', 'T4-604', 'T4 604', 'ROOM', 'T4', 'T4', 6, '604', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-604');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-605', 'T4-605', 'T4 605', 'ROOM', 'T4', 'T4', 6, '605', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-605');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-606', 'T4-606', 'T4 606', 'ROOM', 'T4', 'T4', 6, '606', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-606');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-607', 'T4-607', 'T4 607', 'ROOM', 'T4', 'T4', 6, '607', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-607');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-608', 'T4-608', 'T4 608', 'ROOM', 'T4', 'T4', 6, '608', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-608');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-609', 'T4-609', 'T4 609', 'ROOM', 'T4', 'T4', 6, '609', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-609');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-610', 'T4-610', 'T4 610', 'ROOM', 'T4', 'T4', 6, '610', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-610');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-611', 'T4-611', 'T4 611', 'ROOM', 'T4', 'T4', 6, '611', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-611');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-612', 'T4-612', 'T4 612', 'ROOM', 'T4', 'T4', 6, '612', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-612');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-613', 'T4-613', 'T4 613', 'ROOM', 'T4', 'T4', 6, '613', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-613');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-614', 'T4-614', 'T4 614', 'ROOM', 'T4', 'T4', 6, '614', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-614');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-615', 'T4-615', 'T4 615', 'ROOM', 'T4', 'T4', 6, '615', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-615');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-616', 'T4-616', 'T4 616', 'ROOM', 'T4', 'T4', 6, '616', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-616');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-617', 'T4-617', 'T4 617', 'ROOM', 'T4', 'T4', 6, '617', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-617');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-618', 'T4-618', 'T4 618', 'ROOM', 'T4', 'T4', 6, '618', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-618');
INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, is_demo)
SELECT 'T4-619', 'T4-619', 'T4 619', 'ROOM', 'T4', 'T4', 6, '619', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'T4-619');

-- Module: reservation
-- Demo only; re-running preserves existing rows.
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-101', 'T3-101', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-101');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-102', 'T3-102', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-102');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-103', 'T3-103', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-103');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-104', 'T3-104', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-104');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-105', 'T3-105', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-105');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-106', 'T3-106', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-106');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-107', 'T3-107', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-107');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-108', 'T3-108', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-108');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-109', 'T3-109', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-109');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-110', 'T3-110', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-110');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-111', 'T3-111', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-111');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-112', 'T3-112', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-112');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-113', 'T3-113', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-113');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-114', 'T3-114', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-114');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-115', 'T3-115', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-115');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-116', 'T3-116', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-116');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-117', 'T3-117', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-117');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-118', 'T3-118', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-118');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-119', 'T3-119', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-119');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-202', 'T3-202', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-202');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-203', 'T3-203', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-203');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-204', 'T3-204', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-204');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-205', 'T3-205', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-205');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-206', 'T3-206', 16, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-206');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-207', 'T3-207', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-207');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-208', 'T3-208', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-208');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-209', 'T3-209', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-209');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-210', 'T3-210', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-210');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-211', 'T3-211', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-211');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-212', 'T3-212', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-212');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-213', 'T3-213', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-213');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-214', 'T3-214', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-214');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-215', 'T3-215', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-215');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-216', 'T3-216', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-216');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-217', 'T3-217', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-217');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-218', 'T3-218', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-218');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-219', 'T3-219', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-219');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-301', 'T3-301', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-301');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-302', 'T3-302', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-302');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-303', 'T3-303', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-303');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-304', 'T3-304', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-304');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-305', 'T3-305', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-305');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-306', 'T3-306', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-306');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-307', 'T3-307', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-307');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-308', 'T3-308', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-308');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-309', 'T3-309', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-309');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-310', 'T3-310', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-310');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-311', 'T3-311', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-311');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-312', 'T3-312', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-312');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-313', 'T3-313', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-313');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-314', 'T3-314', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-314');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-315', 'T3-315', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-315');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-316', 'T3-316', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-316');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-317', 'T3-317', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-317');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-318', 'T3-318', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-318');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-319', 'T3-319', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-319');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-401', 'T3-401', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-401');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-402', 'T3-402', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-402');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-403', 'T3-403', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-403');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-404', 'T3-404', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-404');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-405', 'T3-405', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-405');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-406', 'T3-406', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-406');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-407', 'T3-407', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-407');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-408', 'T3-408', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-408');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-409', 'T3-409', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-409');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-410', 'T3-410', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-410');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-411', 'T3-411', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-411');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-412', 'T3-412', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-412');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-413', 'T3-413', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-413');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-414', 'T3-414', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-414');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-415', 'T3-415', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-415');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-416', 'T3-416', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-416');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-417', 'T3-417', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-417');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-418', 'T3-418', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-418');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-419', 'T3-419', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-419');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-501', 'T3-501', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-501');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-502', 'T3-502', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-502');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-503', 'T3-503', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-503');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-504', 'T3-504', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-504');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-505', 'T3-505', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-505');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-506', 'T3-506', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-506');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-507', 'T3-507', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-507');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-508', 'T3-508', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-508');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-509', 'T3-509', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-509');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-510', 'T3-510', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-510');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-511', 'T3-511', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-511');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-512', 'T3-512', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-512');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-513', 'T3-513', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-513');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-514', 'T3-514', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-514');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-515', 'T3-515', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-515');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-516', 'T3-516', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-516');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-517', 'T3-517', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-517');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-518', 'T3-518', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-518');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-519', 'T3-519', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-519');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-601', 'T3-601', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-601');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-602', 'T3-602', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-602');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-603', 'T3-603', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-603');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-604', 'T3-604', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-604');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-605', 'T3-605', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-605');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-606', 'T3-606', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-606');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-607', 'T3-607', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-607');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-608', 'T3-608', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-608');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-609', 'T3-609', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-609');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-610', 'T3-610', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-610');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-611', 'T3-611', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-611');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-612', 'T3-612', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-612');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-613', 'T3-613', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-613');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-614', 'T3-614', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-614');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-615', 'T3-615', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-615');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-616', 'T3-616', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-616');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-617', 'T3-617', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-617');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-618', 'T3-618', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-618');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T3-619', 'T3-619', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T3-619');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-101', 'T4-101', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-101');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-102', 'T4-102', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-102');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-103', 'T4-103', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-103');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-104', 'T4-104', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-104');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-105', 'T4-105', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-105');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-106', 'T4-106', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-106');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-107', 'T4-107', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-107');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-108', 'T4-108', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-108');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-109', 'T4-109', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-109');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-110', 'T4-110', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-110');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-111', 'T4-111', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-111');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-112', 'T4-112', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-112');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-113', 'T4-113', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-113');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-114', 'T4-114', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-114');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-115', 'T4-115', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-115');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-116', 'T4-116', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-116');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-117', 'T4-117', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-117');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-118', 'T4-118', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-118');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-119', 'T4-119', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-119');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-201', 'T4-201', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-201');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-202', 'T4-202', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-202');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-203', 'T4-203', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-203');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-204', 'T4-204', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-204');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-205', 'T4-205', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-205');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-206', 'T4-206', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-206');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-207', 'T4-207', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-207');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-208', 'T4-208', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-208');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-209', 'T4-209', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-209');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-210', 'T4-210', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-210');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-211', 'T4-211', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-211');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-212', 'T4-212', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-212');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-213', 'T4-213', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-213');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-214', 'T4-214', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-214');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-215', 'T4-215', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-215');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-216', 'T4-216', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-216');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-217', 'T4-217', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-217');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-218', 'T4-218', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-218');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-219', 'T4-219', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-219');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-301', 'T4-301', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-301');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-302', 'T4-302', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-302');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-303', 'T4-303', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-303');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-304', 'T4-304', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-304');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-305', 'T4-305', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-305');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-306', 'T4-306', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-306');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-307', 'T4-307', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-307');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-308', 'T4-308', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-308');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-309', 'T4-309', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-309');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-310', 'T4-310', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-310');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-311', 'T4-311', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-311');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-312', 'T4-312', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-312');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-313', 'T4-313', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-313');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-314', 'T4-314', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-314');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-315', 'T4-315', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-315');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-316', 'T4-316', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-316');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-317', 'T4-317', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-317');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-318', 'T4-318', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-318');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-319', 'T4-319', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-319');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-401', 'T4-401', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-401');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-402', 'T4-402', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-402');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-403', 'T4-403', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-403');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-404', 'T4-404', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-404');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-405', 'T4-405', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-405');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-406', 'T4-406', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-406');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-407', 'T4-407', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-407');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-408', 'T4-408', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-408');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-409', 'T4-409', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-409');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-410', 'T4-410', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-410');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-411', 'T4-411', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-411');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-412', 'T4-412', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-412');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-413', 'T4-413', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-413');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-414', 'T4-414', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-414');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-415', 'T4-415', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-415');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-416', 'T4-416', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-416');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-417', 'T4-417', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-417');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-418', 'T4-418', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-418');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-419', 'T4-419', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-419');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-501', 'T4-501', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-501');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-502', 'T4-502', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-502');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-503', 'T4-503', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-503');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-504', 'T4-504', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-504');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-505', 'T4-505', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-505');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-506', 'T4-506', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-506');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-507', 'T4-507', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-507');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-508', 'T4-508', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-508');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-509', 'T4-509', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-509');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-510', 'T4-510', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-510');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-511', 'T4-511', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-511');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-512', 'T4-512', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-512');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-513', 'T4-513', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-513');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-514', 'T4-514', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-514');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-515', 'T4-515', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-515');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-516', 'T4-516', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-516');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-517', 'T4-517', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-517');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-518', 'T4-518', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-518');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-519', 'T4-519', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-519');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-601', 'T4-601', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-601');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-602', 'T4-602', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-602');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-603', 'T4-603', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-603');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-604', 'T4-604', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-604');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-605', 'T4-605', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-605');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-606', 'T4-606', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-606');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-607', 'T4-607', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-607');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-608', 'T4-608', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-608');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-609', 'T4-609', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-609');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-610', 'T4-610', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-610');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-611', 'T4-611', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-611');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-612', 'T4-612', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-612');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-613', 'T4-613', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-613');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-614', 'T4-614', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-614');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-615', 'T4-615', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-615');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-616', 'T4-616', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-616');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-617', 'T4-617', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-617');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-618', 'T4-618', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-618');
INSERT INTO res_resource (id, space_id, capacity, equipment_json, is_demo)
SELECT 'res-T4-619', 'T4-619', 12, '["投影","白板"]', TRUE
WHERE NOT EXISTS (SELECT 1 FROM res_resource WHERE id = 'res-T4-619');

-- Every demo resource is open 08:00-21:00 by default. Re-running is idempotent.
INSERT INTO res_open_rule
  (id, resource_id, weekday, start_minute, end_minute, enabled, is_demo)
SELECT CONCAT('rule-', r.id, '-', d.weekday), r.id, d.weekday, 480, 1260, TRUE, TRUE
FROM res_resource r
CROSS JOIN (
  SELECT 1 AS weekday UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
  UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7
) d
WHERE NOT EXISTS (
  SELECT 1 FROM res_open_rule ru
  WHERE ru.resource_id = r.id AND ru.weekday = d.weekday
);

-- Module: leave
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

-- Module: dorm
-- Owner: dorm. Demo only; re-running preserves existing rows.
-- 注意：宿舍楼/房间行属于 A 的空间主数据（space_node）；此处仅为本地演示插入 D1 楼与两间房，
-- 集成时以 A 的空间台账为准，若 A 已提供同编码空间可直接删除本节 INSERT。

INSERT INTO space_node (id, space_code, name, node_type, building_code, floor_no, room_number, capacity, enabled, is_demo)
SELECT 'dorm-building-d1', 'D1', 'D1 学生宿舍楼', 'BUILDING', 'D1', NULL, NULL, NULL, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'dorm-building-d1');

INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, enabled, is_demo)
SELECT 'dorm-room-d1-101', 'D1-101', 'D1-101 四人间', 'ROOM', 'dorm-building-d1', 'D1', 1, '101', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'dorm-room-d1-101');

INSERT INTO space_node (id, space_code, name, node_type, parent_id, building_code, floor_no, room_number, capacity, enabled, is_demo)
SELECT 'dorm-room-d1-102', 'D1-102', 'D1-102 四人间', 'ROOM', 'dorm-building-d1', 'D1', 1, '102', 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM space_node WHERE id = 'dorm-room-d1-102');

INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-101-1', 'dorm-room-d1-101', '1', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-101-1');
INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-101-2', 'dorm-room-d1-101', '2', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-101-2');
INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-101-3', 'dorm-room-d1-101', '3', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-101-3');
INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-101-4', 'dorm-room-d1-101', '4', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-101-4');
INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-102-1', 'dorm-room-d1-102', '1', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-102-1');
INSERT INTO dorm_bed (id, space_id, bed_code, enabled, is_demo)
SELECT 'dorm-bed-d1-102-2', 'dorm-room-d1-102', '2', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_bed WHERE id = 'dorm-bed-d1-102-2');

-- 有效入住：student-01 住 D1-101-1
INSERT INTO dorm_stay_record (id, bed_id, student_id, starts_at, ends_at, stay_type, change_reason, created_by, updated_by, is_demo)
SELECT 'stay-demo-01', 'dorm-bed-d1-101-1', 'student-01', CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '60' DAY AS DATE), ' 09:00:00') AS DATETIME(3)), NULL, 'CHECK_IN', NULL, 'logistics-01', 'logistics-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_stay_record WHERE id = 'stay-demo-01');

-- 历史入住：student-02 曾住 D1-102-1，后调宿至 D1-101-2
INSERT INTO dorm_stay_record (id, bed_id, student_id, starts_at, ends_at, stay_type, change_reason, created_by, updated_by, is_demo)
SELECT 'stay-demo-03', 'dorm-bed-d1-102-1', 'student-02', CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '90' DAY AS DATE), ' 09:00:00') AS DATETIME(3)), CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '30' DAY AS DATE), ' 09:00:00') AS DATETIME(3)), 'CHECK_IN', NULL, 'logistics-01', 'logistics-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_stay_record WHERE id = 'stay-demo-03');

INSERT INTO dorm_stay_record (id, bed_id, student_id, starts_at, ends_at, stay_type, change_reason, created_by, updated_by, is_demo)
SELECT 'stay-demo-04', 'dorm-bed-d1-101-2', 'student-02', CAST(CONCAT(CAST(CURRENT_DATE - INTERVAL '30' DAY AS DATE), ' 09:00:00') AS DATETIME(3)), NULL, 'TRANSFER', '调整到同层空床', 'logistics-01', 'logistics-01', TRUE
WHERE NOT EXISTS (SELECT 1 FROM dorm_stay_record WHERE id = 'stay-demo-04');

-- Module: portal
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

-- Module: activity
-- Demo events are inserted relative to the current campus day and remain re-runnable.
INSERT INTO act_activity
  (id, title, space_id, starts_at, ends_at, quota, remain_quota, status, is_demo)
SELECT 'act-demo-innovation', '校园创新分享会', 'T3-206',
       CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '1' DAY AS DATE), ' 19:00:00') AS DATETIME(3)),
       CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '1' DAY AS DATE), ' 21:00:00') AS DATETIME(3)),
       40, 40, 'PUBLISHED', TRUE
WHERE NOT EXISTS (SELECT 1 FROM act_activity WHERE id = 'act-demo-innovation');

INSERT INTO act_activity
  (id, title, space_id, starts_at, ends_at, quota, remain_quota, status, is_demo)
SELECT 'act-demo-volunteer', '周末志愿服务', NULL,
       CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '2' DAY AS DATE), ' 09:00:00') AS DATETIME(3)),
       CAST(CONCAT(CAST(CURRENT_DATE + INTERVAL '2' DAY AS DATE), ' 12:00:00') AS DATETIME(3)),
       30, 30, 'PUBLISHED', TRUE
WHERE NOT EXISTS (SELECT 1 FROM act_activity WHERE id = 'act-demo-volunteer');

-- Module: feedback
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

-- Module: ai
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
