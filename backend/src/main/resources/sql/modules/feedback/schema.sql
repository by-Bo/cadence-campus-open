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
