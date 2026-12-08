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
