-- Owner: attendance
-- Phase C1: 考勤任务、考勤记录与人工更正审计。
-- 说明：
--   1. 任务与课次一一对应（class_session_id 唯一），课次时间（biz_date/start_minute/end_minute）
--      是权威时钟；本表只保存"签到窗口"（opens_at/closes_at）与迟到阈值（late_at）。
--   2. status 只持久化 NOT_STARTED / CLOSED / CANCELLED；OPEN 由时间窗口实时推导，
--      避免"定时任务改状态"造成库内状态与真实时间不一致。
--   3. 任务创建时按教学班当前在册名单生成 att_record 快照，后续名单变化不回溯历史任务。
CREATE TABLE IF NOT EXISTS att_task (
    id VARCHAR(64) PRIMARY KEY,
    class_session_id VARCHAR(64) NOT NULL,
    opens_at DATETIME(3) NOT NULL,
    closes_at DATETIME(3) NOT NULL,
    late_at DATETIME(3),
    status VARCHAR(32) NOT NULL,
    cancel_reason VARCHAR(500),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (class_session_id),
    KEY idx_att_task_status_opens (status, opens_at),
    FOREIGN KEY (class_session_id) REFERENCES acad_class_session(id),
    CHECK (opens_at < closes_at),
    CHECK (late_at IS NULL OR (late_at >= opens_at AND late_at <= closes_at)),
    CHECK (status IN ('NOT_STARTED', 'OPEN', 'CLOSED', 'CANCELLED'))
);

-- Owner: attendance
-- 一条 = 某任务中某学生的一次正式考勤。UNIQUE(task_id, student_id) 是重复签到的最终防线。
-- ABSENT 在任务关闭前表示"尚未签到"；关闭后仍未签到且无批准请假的记录视为最终缺勤。
-- source: SYSTEM（创建任务快照）/ STUDENT（学生签到）/ TEACHER（教师人工更正）。
CREATE TABLE IF NOT EXISTS att_record (
    id VARCHAR(64) PRIMARY KEY,
    task_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    leave_id VARCHAR(64),
    status VARCHAR(32) NOT NULL,
    checked_at DATETIME(3),
    source VARCHAR(16) NOT NULL DEFAULT 'SYSTEM',
    correction_reason VARCHAR(500),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (task_id, student_id),
    KEY idx_att_record_student (student_id),
    KEY idx_att_record_task_status (task_id, status),
    FOREIGN KEY (task_id) REFERENCES att_task(id),
    FOREIGN KEY (student_id) REFERENCES sys_account(id),
    FOREIGN KEY (leave_id) REFERENCES leave_request(id),
    CHECK (status IN ('PRESENT', 'LATE', 'ABSENT', 'LEAVE')),
    CHECK (source IN ('SYSTEM', 'STUDENT', 'TEACHER'))
);

-- Owner: attendance
-- 人工更正审计：只追加，不更新、不删除。每次更正保存原状态/新状态、原/新签到时间、
-- 原因、操作人与时间；att_record 当前值可覆盖，但历史仅以本表为准。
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
