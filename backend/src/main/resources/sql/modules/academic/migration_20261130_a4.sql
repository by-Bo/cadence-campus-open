-- Owner: academic
-- Phase A4 增量迁移脚本（手工执行，不参与 scripts/assemble_sql.py 汇总）。
-- 用途：给已建库补上成绩分项满分/排序字段与分项引用索引。
-- 注意：MySQL 8 的 ALTER / CREATE INDEX 不支持 IF NOT EXISTS，本文件每个库只执行一次。
-- 新建库直接执行组长重新汇总后的 schema.sql 即可，无需本文件。
-- 目标：MySQL 8.0.16+。

-- 1. 分项满分与排序（默认满足历史数据与前端"0–100"口径）
ALTER TABLE acad_score_item
    ADD COLUMN max_score DECIMAL(5,2) NOT NULL DEFAULT 100 AFTER weight;
ALTER TABLE acad_score_item
    ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER max_score;
ALTER TABLE acad_score_item
    ADD CONSTRAINT ck_score_item_max_score CHECK (max_score > 0 AND max_score <= 100);

-- 2. 删除分项前的引用检查（唯一键 (release_id, student_id, score_item_id) 的最左列不是 score_item_id）
CREATE INDEX idx_score_record_item ON acad_score_record (score_item_id);

-- 说明：
-- 1) 成绩发布沿用现有 acad_score_release（status = DRAFT / PUBLISHED，release_version 从 1 起）；
--    acad_score_record.release_id 为 NOT NULL，因此"录入"必须先有 DRAFT 版本，
--    发布即把该版本置为 PUBLISHED，不新增表、不新增发布字段。
-- 2) 更正沿用 acad_score_correction（score_record_id + old_score + new_score + reason），
--    更正会就地更新 acad_score_record.score 并追加一条审计行，旧值不会被覆盖丢失。
-- 3) 总成绩与等级由查询时按分项加权计算（HALF_UP，2 位小数），不新增冗余列。
