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
