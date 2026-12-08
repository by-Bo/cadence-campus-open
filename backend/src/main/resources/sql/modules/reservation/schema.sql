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
