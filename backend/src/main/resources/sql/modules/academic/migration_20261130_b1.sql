-- Owner: academic
-- Phase B1 增量迁移脚本（手工执行，不参与 scripts/assemble_sql.py 汇总）。
-- 用途：给已建库补上批次预检统计/确认信息与预检行数据表。
-- 注意：MySQL 8 的 ALTER TABLE 不支持 IF NOT EXISTS，本文件每个库只执行一次。
-- 新建库直接执行组长重新汇总后的 schema.sql 即可，无需本文件。
-- 目标：MySQL 8.0.16+。

-- 1. 批次主表补充字段（文件名、业务上下文、预检统计、确认信息、失败摘要）
ALTER TABLE sys_import_batch
    ADD COLUMN file_name VARCHAR(255) NULL AFTER error_detail;
ALTER TABLE sys_import_batch
    ADD COLUMN context_json VARCHAR(2000) NULL AFTER file_name;
ALTER TABLE sys_import_batch
    ADD COLUMN valid_rows INT NOT NULL DEFAULT 0 AFTER context_json;
ALTER TABLE sys_import_batch
    ADD COLUMN invalid_rows INT NOT NULL DEFAULT 0 AFTER valid_rows;
ALTER TABLE sys_import_batch
    ADD COLUMN confirmed_at DATETIME(3) NULL AFTER invalid_rows;
ALTER TABLE sys_import_batch
    ADD COLUMN confirmed_by VARCHAR(64) NULL AFTER confirmed_at;
ALTER TABLE sys_import_batch
    ADD COLUMN failure_summary VARCHAR(1000) NULL AFTER confirmed_by;

-- 2. 预检行数据表（确认时重新读取并二次校验；不保存原始 Excel 文件）
CREATE TABLE IF NOT EXISTS sys_import_batch_row (
    id VARCHAR(64) PRIMARY KEY,
    batch_id VARCHAR(64) NOT NULL,
    row_no INT NOT NULL,
    business_key VARCHAR(64),
    normalized_json TEXT,
    error_detail TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (batch_id, row_no),
    FOREIGN KEY (batch_id) REFERENCES sys_import_batch(id)
);

-- 说明：
-- 1) 批次状态只有 PREVIEW / CONFIRMED；确认失败时整体回滚，批次保持 PREVIEW 并仅写入
--    failure_summary（独立事务），操作人修正数据后可重试。
-- 2) 预检行用 normalized_json（TEXT）保存标准化数据，用 error_detail 保存行级错误，
--    避免为不同业务建不同的行表。
