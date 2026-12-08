-- MySQL 8. Generated from sql/modules; edit module sources and reassemble.
-- Module: identity
-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_account (
    id VARCHAR(64) PRIMARY KEY,
    account_no VARCHAR(64) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    password_hash VARCHAR(255),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    must_change_pwd BOOLEAN NOT NULL DEFAULT TRUE,
    token_version BIGINT NOT NULL DEFAULT 0,
    phone VARCHAR(64),
    email VARCHAR(128),
    avatar VARCHAR(255),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (account_no)
);

-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_role (
    id VARCHAR(64) PRIMARY KEY,
    role_code VARCHAR(32) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    page_codes TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (role_code)
);

-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_org_node (
    id VARCHAR(64) PRIMARY KEY,
    org_code VARCHAR(64) NOT NULL,
    org_name VARCHAR(128) NOT NULL,
    node_type VARCHAR(32) NOT NULL,
    parent_id VARCHAR(64),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (org_code),
    FOREIGN KEY (parent_id) REFERENCES sys_org_node(id)
);

-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_class_member (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    org_id VARCHAR(64) NOT NULL,
    member_role VARCHAR(32) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (account_id, org_id, member_role),
    FOREIGN KEY (account_id) REFERENCES sys_account(id),
    FOREIGN KEY (org_id) REFERENCES sys_org_node(id)
);

-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_role_grant (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    role_id VARCHAR(64) NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(64) NOT NULL,
    override_booking BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (account_id, role_id, scope_type, scope_id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id)
);

-- Owner: identity
CREATE TABLE IF NOT EXISTS sys_pwd_reset_req (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    request_no VARCHAR(64) NOT NULL,
    query_secret_hash VARCHAR(255) NOT NULL,
    reset_code_hash VARCHAR(255),
    reset_token_hash CHAR(64),
    status VARCHAR(32) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    expires_at DATETIME(3),
    reset_expires_at DATETIME(3),
    consumed_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (request_no),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Module: space
-- Owner: space
CREATE TABLE IF NOT EXISTS space_node (
    id VARCHAR(64) PRIMARY KEY,
    space_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    node_type VARCHAR(16) NOT NULL,
    parent_id VARCHAR(64),
    building_code VARCHAR(32),
    floor_no INT,
    room_number VARCHAR(16),
    capacity INT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (space_code),
    FOREIGN KEY (parent_id) REFERENCES space_node(id),
    CHECK (capacity IS NULL OR capacity >= 0)
);

-- Module: system
-- Owner: system
CREATE TABLE IF NOT EXISTS sys_param (
    id VARCHAR(64) PRIMARY KEY,
    param_key VARCHAR(128) NOT NULL,
    param_value TEXT NOT NULL,
    description VARCHAR(255),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (param_key)
);

-- Owner: system
CREATE TABLE IF NOT EXISTS sys_dict (
    id VARCHAR(64) PRIMARY KEY,
    dict_type VARCHAR(64) NOT NULL,
    item_code VARCHAR(64) NOT NULL,
    item_label VARCHAR(128) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (dict_type, item_code)
);

-- Owner: system
CREATE TABLE IF NOT EXISTS sys_audit_log (
    id VARCHAR(64) PRIMARY KEY,
    actor_id VARCHAR(64),
    active_role VARCHAR(32),
    module_name VARCHAR(64) NOT NULL,
    action_code VARCHAR(64) NOT NULL,
    biz_id VARCHAR(64),
    trace_id VARCHAR(64),
    outcome VARCHAR(32) NOT NULL,
    before_snapshot TEXT,
    after_snapshot TEXT,
    duration_ms BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (actor_id) REFERENCES sys_account(id)
);

-- Owner: system
CREATE TABLE IF NOT EXISTS sys_attachment (
    id VARCHAR(64) PRIMARY KEY,
    owner_id VARCHAR(64) NOT NULL,
    biz_type VARCHAR(64) NOT NULL,
    biz_id VARCHAR(64) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(255) NOT NULL,
    mime_type VARCHAR(128) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (storage_key),
    FOREIGN KEY (owner_id) REFERENCES sys_account(id)
);

-- Module: common
-- Owner: common
CREATE TABLE IF NOT EXISTS sys_idempotency_record (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    biz_type VARCHAR(64) NOT NULL,
    idem_key VARCHAR(128) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    result_snapshot TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (account_id, biz_type, idem_key),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Module: notify
-- Owner: notify
CREATE TABLE IF NOT EXISTS notify_template (
    id VARCHAR(64) PRIMARY KEY,
    template_code VARCHAR(64) NOT NULL,
    title_template VARCHAR(255) NOT NULL,
    body_template TEXT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (template_code)
);

-- Owner: notify
CREATE TABLE IF NOT EXISTS notify_outbox (
    id VARCHAR(64) PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL,
    recipient_id VARCHAR(64) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    biz_type VARCHAR(64) NOT NULL,
    biz_id VARCHAR(64) NOT NULL,
    payload_json TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(3),
    claimed_until DATETIME(3),
    last_error VARCHAR(255),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (event_id, recipient_id, channel),
    FOREIGN KEY (recipient_id) REFERENCES sys_account(id)
);

-- Owner: notify
CREATE TABLE IF NOT EXISTS notify_message (
    id VARCHAR(64) PRIMARY KEY,
    outbox_id VARCHAR(64) NOT NULL,
    recipient_id VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    target_path VARCHAR(255),
    read_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (outbox_id),
    FOREIGN KEY (outbox_id) REFERENCES notify_outbox(id),
    FOREIGN KEY (recipient_id) REFERENCES sys_account(id)
);

-- Module: academic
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

-- Module: reservation
-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_resource (
    id VARCHAR(64) PRIMARY KEY,
    space_id VARCHAR(64) NOT NULL,
    capacity INT NOT NULL,
    equipment_json TEXT NOT NULL,
    auto_approve BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (space_id),
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    CHECK (capacity > 0)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_open_rule (
    id VARCHAR(64) PRIMARY KEY,
    resource_id VARCHAR(64) NOT NULL,
    weekday INT NOT NULL,
    start_minute INT NOT NULL,
    end_minute INT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (resource_id) REFERENCES res_resource(id),
    CHECK (weekday BETWEEN 1 AND 7 AND start_minute >= 0 AND end_minute <= 1440 AND start_minute < end_minute AND MOD(start_minute,5)=0 AND MOD(end_minute,5)=0)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_open_rule_history (
    id VARCHAR(64) PRIMARY KEY,
    rule_id VARCHAR(64) NOT NULL,
    snapshot_json TEXT NOT NULL,
    effective_at DATETIME(3) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (rule_id) REFERENCES res_open_rule(id)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_reservation (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    resource_id VARCHAR(64) NOT NULL,
    biz_no VARCHAR(64) NOT NULL,
    biz_date DATE NOT NULL,
    start_minute INT NOT NULL,
    end_minute INT NOT NULL,
    people INT NOT NULL,
    projector BOOLEAN NOT NULL DEFAULT FALSE,
    purpose VARCHAR(500) NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    review_deadline DATETIME(3),
    checked_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (biz_no),
    FOREIGN KEY (account_id) REFERENCES sys_account(id),
    FOREIGN KEY (resource_id) REFERENCES res_resource(id),
    CHECK (people > 0 AND start_minute >= 0 AND end_minute <= 1440 AND start_minute < end_minute AND MOD(start_minute,5)=0 AND MOD(end_minute,5)=0)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_reservation_action (
    id VARCHAR(64) PRIMARY KEY,
    reservation_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(64),
    action_code VARCHAR(32) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    reason VARCHAR(500),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (reservation_id) REFERENCES res_reservation(id),
    FOREIGN KEY (actor_id) REFERENCES sys_account(id)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_occupied_slot (
    id VARCHAR(64) PRIMARY KEY,
    space_id VARCHAR(64) NOT NULL,
    biz_date DATE NOT NULL,
    slot_start INT NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id VARCHAR(64) NOT NULL,
    reservation_id VARCHAR(64),
    class_session_id VARCHAR(64),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_space_date_slot UNIQUE (space_id, biz_date, slot_start),
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    FOREIGN KEY (reservation_id) REFERENCES res_reservation(id),
    FOREIGN KEY (class_session_id) REFERENCES acad_class_session(id),
    CHECK (slot_start >= 0 AND slot_start < 1440 AND MOD(slot_start,5)=0)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_occupancy_event (
    id VARCHAR(64) PRIMARY KEY,
    space_id VARCHAR(64) NOT NULL,
    biz_date DATE NOT NULL,
    slot_start INT NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id VARCHAR(64) NOT NULL,
    action_code VARCHAR(32) NOT NULL,
    event_at DATETIME(3) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (space_id) REFERENCES space_node(id)
);

-- Owner: reservation
CREATE TABLE IF NOT EXISTS res_check_in (
    id VARCHAR(64) PRIMARY KEY,
    reservation_id VARCHAR(64) NOT NULL,
    operator_id VARCHAR(64) NOT NULL,
    checked_at DATETIME(3) NOT NULL,
    mode VARCHAR(32) NOT NULL,
    reason VARCHAR(500),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (reservation_id),
    FOREIGN KEY (reservation_id) REFERENCES res_reservation(id),
    FOREIGN KEY (operator_id) REFERENCES sys_account(id)
);

-- Module: leave
-- Owner: leave
CREATE TABLE IF NOT EXISTS leave_request (
    id VARCHAR(64) PRIMARY KEY,
    student_id VARCHAR(64) NOT NULL,
    approver_id VARCHAR(64),
    starts_at DATETIME(3) NOT NULL,
    ends_at DATETIME(3) NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (student_id) REFERENCES sys_account(id),
    FOREIGN KEY (approver_id) REFERENCES sys_account(id),
    CHECK (starts_at < ends_at)
);

-- Owner: leave
CREATE TABLE IF NOT EXISTS leave_action (
    id VARCHAR(64) PRIMARY KEY,
    leave_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(64),
    action_code VARCHAR(32) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    reason VARCHAR(500),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (leave_id) REFERENCES leave_request(id),
    FOREIGN KEY (actor_id) REFERENCES sys_account(id)
);

-- Module: attendance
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

-- Module: repair
-- Owner: repair
CREATE TABLE IF NOT EXISTS repair_order (
    id VARCHAR(64) PRIMARY KEY,
    reporter_id VARCHAR(64) NOT NULL,
    space_id VARCHAR(64) NOT NULL,
    technician_id VARCHAR(64),
    category_code VARCHAR(64) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    accepted_at DATETIME(3),
    completed_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (reporter_id) REFERENCES sys_account(id),
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    FOREIGN KEY (technician_id) REFERENCES sys_account(id)
);

-- Owner: repair
CREATE TABLE IF NOT EXISTS repair_action (
    id VARCHAR(64) PRIMARY KEY,
    order_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(64),
    action_code VARCHAR(32) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    detail TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (order_id) REFERENCES repair_order(id),
    FOREIGN KEY (actor_id) REFERENCES sys_account(id)
);

-- Owner: repair
CREATE TABLE IF NOT EXISTS repair_dispatch_rule (
    id VARCHAR(64) PRIMARY KEY,
    space_id VARCHAR(64) NOT NULL,
    technician_id VARCHAR(64) NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    FOREIGN KEY (technician_id) REFERENCES sys_account(id)
);

-- Module: dorm
-- Owner: dorm
CREATE TABLE IF NOT EXISTS dorm_bed (
    id VARCHAR(64) PRIMARY KEY,
    space_id VARCHAR(64) NOT NULL,
    bed_code VARCHAR(64) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (space_id, bed_code),
    FOREIGN KEY (space_id) REFERENCES space_node(id)
);

-- Owner: dorm
CREATE TABLE IF NOT EXISTS dorm_stay_record (
    id VARCHAR(64) PRIMARY KEY,
    bed_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    starts_at DATETIME(3) NOT NULL,
    ends_at DATETIME(3),
    stay_type VARCHAR(32) NOT NULL DEFAULT 'CHECK_IN',
    change_reason VARCHAR(500),
    active_bed_id VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN ends_at IS NULL THEN bed_id ELSE NULL END),
    active_student_id VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN ends_at IS NULL THEN student_id ELSE NULL END),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (active_bed_id),
    UNIQUE (active_student_id),
    FOREIGN KEY (bed_id) REFERENCES dorm_bed(id),
    FOREIGN KEY (student_id) REFERENCES sys_account(id),
    CHECK (ends_at IS NULL OR starts_at < ends_at)
);

-- Module: portal
-- Owner: portal
CREATE TABLE IF NOT EXISTS portal_notice (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    visible_roles TEXT NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    published_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE
);

-- Owner: portal
CREATE TABLE IF NOT EXISTS portal_notice_read (
    id VARCHAR(64) PRIMARY KEY,
    notice_id VARCHAR(64) NOT NULL,
    account_id VARCHAR(64) NOT NULL,
    read_at DATETIME(3) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (notice_id, account_id),
    FOREIGN KEY (notice_id) REFERENCES portal_notice(id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Owner: portal
CREATE TABLE IF NOT EXISTS portal_guide (
    id VARCHAR(64) PRIMARY KEY,
    guide_code VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (guide_code)
);

-- Owner: portal
CREATE TABLE IF NOT EXISTS portal_guide_version (
    id VARCHAR(64) PRIMARY KEY,
    guide_id VARCHAR(64) NOT NULL,
    version_no INT NOT NULL,
    content TEXT NOT NULL,
    visible_roles TEXT NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    effective_from DATETIME(3),
    effective_to DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (guide_id, version_no),
    FOREIGN KEY (guide_id) REFERENCES portal_guide(id)
);

-- Module: activity
-- Owner: activity
CREATE TABLE IF NOT EXISTS act_activity (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    space_id VARCHAR(64),
    starts_at DATETIME(3) NOT NULL,
    ends_at DATETIME(3) NOT NULL,
    quota INT NOT NULL,
    remain_quota INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (space_id) REFERENCES space_node(id),
    CHECK (starts_at < ends_at AND quota >= 0 AND remain_quota BETWEEN 0 AND quota)
);

-- Owner: activity
CREATE TABLE IF NOT EXISTS act_signup (
    id VARCHAR(64) PRIMARY KEY,
    activity_id VARCHAR(64) NOT NULL,
    account_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    cancelled_at DATETIME(3),
    checked_at DATETIME(3),
    active_account_id VARCHAR(64) GENERATED ALWAYS AS (CASE WHEN cancelled_at IS NULL THEN account_id ELSE NULL END),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (activity_id, active_account_id),
    FOREIGN KEY (activity_id) REFERENCES act_activity(id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Module: lostfound
-- Owner: lostfound
CREATE TABLE IF NOT EXISTS lf_post (
    id VARCHAR(64) PRIMARY KEY,
    publisher_id VARCHAR(64) NOT NULL,
    space_id VARCHAR(64),
    post_type VARCHAR(16) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (publisher_id) REFERENCES sys_account(id),
    FOREIGN KEY (space_id) REFERENCES space_node(id)
);

-- Owner: lostfound
CREATE TABLE IF NOT EXISTS lf_claim (
    id VARCHAR(64) PRIMARY KEY,
    post_id VARCHAR(64) NOT NULL,
    claimant_id VARCHAR(64) NOT NULL,
    verification_note TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    handed_over_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (post_id) REFERENCES lf_post(id),
    FOREIGN KEY (claimant_id) REFERENCES sys_account(id)
);

-- Module: feedback
-- Owner: feedback
CREATE TABLE IF NOT EXISTS fb_ticket (
    id VARCHAR(64) PRIMARY KEY,
    submitter_id VARCHAR(64) NOT NULL,
    assignee_id VARCHAR(64),
    category_code VARCHAR(64) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    rating INT,
    rating_comment VARCHAR(500),
    rated_at DATETIME(3),
    closed_at DATETIME(3),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (submitter_id) REFERENCES sys_account(id),
    FOREIGN KEY (assignee_id) REFERENCES sys_account(id),
    CHECK (rating IS NULL OR (rating BETWEEN 1 AND 5))
);

-- Owner: feedback
CREATE TABLE IF NOT EXISTS fb_ticket_action (
    id VARCHAR(64) PRIMARY KEY,
    ticket_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(64),
    action_code VARCHAR(32) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    note TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (ticket_id) REFERENCES fb_ticket(id),
    FOREIGN KEY (actor_id) REFERENCES sys_account(id)
);

-- Module: ai
-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_knowledge_chunk (
    id VARCHAR(64) PRIMARY KEY,
    guide_version_id VARCHAR(64) NOT NULL,
    section_anchor VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    visible_roles TEXT NOT NULL,
    effective_from DATETIME(3),
    effective_to DATETIME(3),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (guide_version_id, section_anchor),
    FOREIGN KEY (guide_version_id) REFERENCES portal_guide_version(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_qa_log (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    question_redacted TEXT NOT NULL,
    answer_redacted TEXT,
    citations_json TEXT,
    mode VARCHAR(32) NOT NULL,
    trace_id VARCHAR(64),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_qa_feedback (
    id VARCHAR(64) PRIMARY KEY,
    qa_id VARCHAR(64) NOT NULL,
    account_id VARCHAR(64) NOT NULL,
    rating VARCHAR(32) NOT NULL,
    comment_redacted TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (qa_id, account_id),
    FOREIGN KEY (qa_id) REFERENCES ai_qa_log(id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_eval_case (
    id VARCHAR(64) PRIMARY KEY,
    case_code VARCHAR(64) NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    question TEXT NOT NULL,
    expected_json TEXT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (case_code)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_eval_run (
    id VARCHAR(64) PRIMARY KEY,
    case_id VARCHAR(64) NOT NULL,
    run_id VARCHAR(64) NOT NULL,
    passed BOOLEAN NOT NULL,
    result_json TEXT NOT NULL,
    model_version VARCHAR(128),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (run_id, case_id),
    FOREIGN KEY (case_id) REFERENCES ai_eval_case(id)
);

-- Module: analytics
-- Analytics uses read-only domain interfaces and derived metrics; no duplicate fact table in M0.
