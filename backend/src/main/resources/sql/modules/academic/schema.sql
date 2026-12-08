-- Owner: academic
CREATE TABLE IF NOT EXISTS sys_import_batch (
    id VARCHAR(64) PRIMARY KEY,
    operator_id VARCHAR(64) NOT NULL,
    biz_type VARCHAR(64) NOT NULL,
    source_sha256 CHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    total_rows INT NOT NULL,
    error_detail TEXT,
    file_name VARCHAR(255),
    context_json VARCHAR(2000),
    valid_rows INT NOT NULL DEFAULT 0,
    invalid_rows INT NOT NULL DEFAULT 0,
    confirmed_at DATETIME(3),
    confirmed_by VARCHAR(64),
    failure_summary VARCHAR(1000),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (operator_id) REFERENCES sys_account(id)
);

-- Owner: academic
-- Phase B1: 预检行数据。一行 = Excel 的一条数据行，保存标准化后的业务数据与行级错误，
-- 供"确认导入"时重新读取并二次校验；不保存原始 Excel 文件本身。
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

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_semester (
    id VARCHAR(64) PRIMARY KEY,
    semester_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (semester_code),
    CHECK (start_date <= end_date)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_calendar_override (
    id VARCHAR(64) PRIMARY KEY,
    semester_id VARCHAR(64) NOT NULL,
    biz_date DATE NOT NULL,
    replacement_date DATE,
    override_type VARCHAR(32) NOT NULL,
    reason VARCHAR(255),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (semester_id, biz_date),
    FOREIGN KEY (semester_id) REFERENCES acad_semester(id),
    CHECK (override_type IN ('HOLIDAY', 'MAKEUP'))
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_course (
    id VARCHAR(64) PRIMARY KEY,
    course_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    credits DECIMAL(5,2) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (course_code)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_teaching_class (
    id VARCHAR(64) PRIMARY KEY,
    semester_id VARCHAR(64) NOT NULL,
    course_id VARCHAR(64) NOT NULL,
    teacher_id VARCHAR(64) NOT NULL,
    class_code VARCHAR(64) NOT NULL,
    capacity INT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (semester_id, class_code),
    FOREIGN KEY (semester_id) REFERENCES acad_semester(id),
    FOREIGN KEY (course_id) REFERENCES acad_course(id),
    FOREIGN KEY (teacher_id) REFERENCES sys_account(id),
    CHECK (capacity IS NULL OR capacity > 0)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_enrollment (
    id VARCHAR(64) PRIMARY KEY,
    teaching_class_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (teaching_class_id, student_id),
    FOREIGN KEY (teaching_class_id) REFERENCES acad_teaching_class(id),
    FOREIGN KEY (student_id) REFERENCES sys_account(id)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_class_session (
    id VARCHAR(64) PRIMARY KEY,
    teaching_class_id VARCHAR(64) NOT NULL,
    space_id VARCHAR(64) NOT NULL,
    period_id VARCHAR(64),
    biz_date DATE NOT NULL,
    start_minute INT NOT NULL,
    end_minute INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    KEY idx_class_session_space_date (space_id, biz_date),
    KEY idx_class_session_class_date (teaching_class_id, biz_date),
    FOREIGN KEY (teaching_class_id) REFERENCES acad_teaching_class(id),
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    CHECK (start_minute >= 0 AND end_minute <= 1440 AND start_minute < end_minute AND MOD(start_minute,5)=0 AND MOD(end_minute,5)=0)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_exam (
    id VARCHAR(64) PRIMARY KEY,
    teaching_class_id VARCHAR(64) NOT NULL,
    space_id VARCHAR(64) NOT NULL,
    starts_at DATETIME(3) NOT NULL,
    ends_at DATETIME(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (teaching_class_id) REFERENCES acad_teaching_class(id),
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    CHECK (starts_at < ends_at)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_score_item (
    id VARCHAR(64) PRIMARY KEY,
    teaching_class_id VARCHAR(64) NOT NULL,
    item_code VARCHAR(64) NOT NULL,
    item_name VARCHAR(128) NOT NULL,
    weight DECIMAL(5,2) NOT NULL,
    max_score DECIMAL(5,2) NOT NULL DEFAULT 100,
    sort_order INT NOT NULL DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (teaching_class_id, item_code),
    FOREIGN KEY (teaching_class_id) REFERENCES acad_teaching_class(id),
    CHECK (weight >= 0 AND weight <= 100),
    CHECK (max_score > 0 AND max_score <= 100)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_score_release (
    id VARCHAR(64) PRIMARY KEY,
    teaching_class_id VARCHAR(64) NOT NULL,
    release_version INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    published_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (teaching_class_id, release_version),
    FOREIGN KEY (teaching_class_id) REFERENCES acad_teaching_class(id)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_score_record (
    id VARCHAR(64) PRIMARY KEY,
    release_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    score_item_id VARCHAR(64) NOT NULL,
    score DECIMAL(5,2) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (release_id, student_id, score_item_id),
    KEY idx_score_record_item (score_item_id),
    FOREIGN KEY (release_id) REFERENCES acad_score_release(id),
    FOREIGN KEY (student_id) REFERENCES sys_account(id),
    FOREIGN KEY (score_item_id) REFERENCES acad_score_item(id),
    CHECK (score >= 0 AND score <= 100)
);

-- Owner: academic
CREATE TABLE IF NOT EXISTS acad_score_correction (
    id VARCHAR(64) PRIMARY KEY,
    score_record_id VARCHAR(64) NOT NULL,
    old_score DECIMAL(5,2) NOT NULL,
    new_score DECIMAL(5,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (score_record_id) REFERENCES acad_score_record(id)
);

-- Owner: academic
-- Phase A1: 节次（教学时间片）。一条 = 某学期内第 N 节的名称与起止时刻。
-- 由 academic 维护；acad_class_session 仍以 start_minute/end_minute 落库，节次用于展示与录入换算。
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

-- Owner: academic
-- 教师课表导入变更审核单：当权限规则要求教务审核时暂存批次并待教务审批，通过后原子写入课表。
CREATE TABLE IF NOT EXISTS acad_schedule_change_request (
    id VARCHAR(64) PRIMARY KEY,
    batch_id VARCHAR(64) NOT NULL,
    semester_id VARCHAR(64) NOT NULL,
    applicant_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    reason VARCHAR(500),
    summary_json MEDIUMTEXT,
    reviewer_id VARCHAR(64),
    review_comment VARCHAR(500),
    reviewed_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (batch_id),
    FOREIGN KEY (batch_id) REFERENCES sys_import_batch(id),
    FOREIGN KEY (semester_id) REFERENCES acad_semester(id),
    FOREIGN KEY (applicant_id) REFERENCES sys_account(id)
);
