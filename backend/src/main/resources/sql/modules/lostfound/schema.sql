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
