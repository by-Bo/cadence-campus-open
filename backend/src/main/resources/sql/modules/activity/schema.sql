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
