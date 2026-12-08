-- Owner: attendance
-- Phase C1 增量迁移脚本（只给已建库补结构；新建库直接执行汇总后的 schema.sql 即可）。
-- 本文件不参与根 schema 自动汇总；由项目负责人按库手动执行一次。
-- 目标：MySQL 8.0.16+。MySQL 的 ALTER / CREATE INDEX 不支持 IF NOT EXISTS，请勿重复执行。
--
-- 变更摘要：
--   1. att_task 增加 late_at（迟到阈值）与 cancel_reason（取消原因）。
--   2. att_task(class_session_id) 唯一：一个课次只能有一个考勤任务。
--   3. att_record 增加 source（SYSTEM/STUDENT/TEACHER），并补查询索引。
--   4. 新增 att_correction 人工更正审计表。
--
-- 执行前检查：若库中已有同一课次的多条 att_task，唯一索引会失败，需先人工清理重复任务。
-- 本脚本不删除、不改写任何既有考勤记录。

ALTER TABLE att_task
    ADD COLUMN late_at DATETIME(3) NULL AFTER closes_at,
    ADD COLUMN cancel_reason VARCHAR(500) NULL AFTER status;

CREATE UNIQUE INDEX uk_att_task_class_session ON att_task (class_session_id);
CREATE INDEX idx_att_task_status_opens ON att_task (status, opens_at);

-- 状态约束与模块 schema 对齐；若历史数据存在非法状态，下面的 ALTER 会失败，需先人工核对。
ALTER TABLE att_task
    ADD CONSTRAINT chk_att_task_status CHECK (status IN ('NOT_STARTED', 'OPEN', 'CLOSED', 'CANCELLED')),
    ADD CONSTRAINT chk_att_task_late_at CHECK (late_at IS NULL OR (late_at >= opens_at AND late_at <= closes_at));

ALTER TABLE att_record
    ADD COLUMN source VARCHAR(16) NOT NULL DEFAULT 'SYSTEM' AFTER checked_at;

ALTER TABLE att_record
    ADD CONSTRAINT chk_att_record_status CHECK (status IN ('PRESENT', 'LATE', 'ABSENT', 'LEAVE')),
    ADD CONSTRAINT chk_att_record_source CHECK (source IN ('SYSTEM', 'STUDENT', 'TEACHER'));

CREATE INDEX idx_att_record_student ON att_record (student_id);
CREATE INDEX idx_att_record_task_status ON att_record (task_id, status);

CREATE TABLE IF NOT EXISTS att_correction (
    id VARCHAR(64) PRIMARY KEY,
    record_id VARCHAR(64) NOT NULL,
    task_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    old_status VARCHAR(32) NOT NULL,
    new_status VARCHAR(32) NOT NULL,
    old_checked_at DATETIME(3),
    new_checked_at DATETIME(3),
    reason VARCHAR(500) NOT NULL,
    operator_id VARCHAR(64) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    KEY idx_att_correction_record (record_id, created_at),
    KEY idx_att_correction_task_student (task_id, student_id, created_at),
    FOREIGN KEY (record_id) REFERENCES att_record(id),
    FOREIGN KEY (task_id) REFERENCES att_task(id),
    CHECK (old_status IN ('PRESENT', 'LATE', 'ABSENT', 'LEAVE')),
    CHECK (new_status IN ('PRESENT', 'LATE', 'ABSENT', 'LEAVE'))
);

-- 说明：不新增 teaching_class_id / biz_date / 星期 / 周次等可推导列。
-- 教学班、课程、日期、起止时间全部通过 att_task.class_session_id →
-- acad_class_session → acad_teaching_class / acad_course 联表获得，避免双写不一致。
