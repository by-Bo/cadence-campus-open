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
