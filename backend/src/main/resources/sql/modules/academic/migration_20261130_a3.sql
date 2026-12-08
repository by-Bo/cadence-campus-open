-- Owner: academic
-- Phase A3 增量迁移脚本（手工执行，不参与 scripts/assemble_sql.py 汇总）。
-- 用途：给已建库补上排课所需的节次引用与冲突检测索引。
-- 注意：MySQL 8 的 ALTER / CREATE INDEX 不支持 IF NOT EXISTS，本文件每个库只执行一次。
-- 新建库直接执行组长重新汇总后的 schema.sql 即可，无需本文件。
-- 目标：MySQL 8.0.16+。

-- 1. 课次引用节次（用于展示"第几节"与按节次筛选；起止分钟仍是占用/冲突的权威几何）
--    说明：acad_period 在 assemble_sql.py 的模块顺序中晚于 academic 表，
--         因此这里不加物理外键，仅由 Service 侧校验 period_id 有效性。
ALTER TABLE acad_class_session
    ADD COLUMN period_id VARCHAR(64) NULL AFTER space_id;

-- 2. 冲突检测索引：教室冲突按 (space_id, biz_date) 过滤；教学班/教师冲突按 (teaching_class_id, biz_date) 过滤
CREATE INDEX idx_class_session_space_date ON acad_class_session (space_id, biz_date);
CREATE INDEX idx_class_session_class_date ON acad_class_session (teaching_class_id, biz_date);

-- 说明：本轮不新增 week_start / week_end / weekday 列。
-- 真实模型是"每次课一行（biz_date + start_minute/end_minute）"，
-- 周次范围只在创建时展开为多条课次；再存一份周次/星期会与 biz_date 重复。
