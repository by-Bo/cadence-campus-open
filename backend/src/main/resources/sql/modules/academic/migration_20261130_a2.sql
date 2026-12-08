-- Owner: academic
-- Phase A2 增量迁移脚本（手工执行，不参与 scripts/assemble_sql.py 汇总）。
-- 用途：已执行过旧版根 schema.sql 的开发库，补上教学班容量字段。
-- 注意：MySQL 8 的 ALTER TABLE ADD COLUMN 不支持 IF NOT EXISTS，本文件每个库只执行一次。
-- 新建库直接执行组长重新汇总后的 schema.sql 即可，无需本文件。
-- 目标：MySQL 8.0.16+（CHECK 约束需要 8.0.16 及以上）。

-- 1. 教学班容量：NULL 表示不限制容量的历史数据，> 0 表示可容纳的学生上限
ALTER TABLE acad_teaching_class
    ADD COLUMN capacity INT NULL AFTER class_code;

-- 2. 容量取值约束（NULL 合法，其余必须大于 0）
ALTER TABLE acad_teaching_class
    ADD CONSTRAINT ck_teaching_class_capacity CHECK (capacity IS NULL OR capacity > 0);

-- 说明：
-- 1) acad_enrollment 已存在 UNIQUE (teaching_class_id, student_id)，名单去重无需新增索引。
-- 2) 本轮未新增教学班状态字段：现有表没有可用状态列，按任务约定不擅自引入状态体系，
--    "开课/结束"等状态能力待组长确认后另立增量。
