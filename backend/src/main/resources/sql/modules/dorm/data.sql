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
