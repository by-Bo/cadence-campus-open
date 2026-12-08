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
