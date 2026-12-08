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
