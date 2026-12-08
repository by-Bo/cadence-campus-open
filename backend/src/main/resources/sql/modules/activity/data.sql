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
