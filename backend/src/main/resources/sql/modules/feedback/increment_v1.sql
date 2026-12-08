-- Owner: feedback
-- Increment for databases initialised with the M0 baseline (schema.sql already contains this).
ALTER TABLE fb_ticket
    ADD COLUMN rating INT NULL,
    ADD COLUMN rating_comment VARCHAR(500) NULL,
    ADD COLUMN rated_at DATETIME(3) NULL;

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
