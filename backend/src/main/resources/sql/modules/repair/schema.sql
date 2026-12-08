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
