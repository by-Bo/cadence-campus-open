-- Owner: academic
-- Phase A1 增量迁移脚本（手工执行，不参与 scripts/assemble_sql.py 汇总）。
-- 用途：已执行过旧版根 schema.sql 的开发库，补齐 A1 新增结构。
-- 注意：本文件的 ALTER 语句不具备幂等性，每个库只执行一次；新建库直接执行汇总后的 schema.sql 即可，无需本文件。
-- 目标：MySQL 8.0.16+（CHECK 约束需要 8.0.16 及以上）。

-- 1. 节次表（新表）
CREATE TABLE IF NOT EXISTS acad_period (
    id VARCHAR(64) PRIMARY KEY,
    semester_id VARCHAR(64) NOT NULL,
    period_no INT NOT NULL,
    name VARCHAR(64) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (semester_id, period_no),
    FOREIGN KEY (semester_id) REFERENCES acad_semester(id),
    CHECK (period_no > 0),
    CHECK (start_time < end_time)
);

-- 2. 校历调整：补充修改原因
ALTER TABLE acad_calendar_override
    ADD COLUMN reason VARCHAR(255) NULL AFTER override_type;

-- 3. 校历调整：限定类型取值（HOLIDAY 停课 / MAKEUP 补课调休）
ALTER TABLE acad_calendar_override
    ADD CONSTRAINT ck_calendar_override_type CHECK (override_type IN ('HOLIDAY', 'MAKEUP'));
