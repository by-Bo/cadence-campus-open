-- Owner: identity - incremental migration for A's authentication/RBAC implementation.
-- Apply once to an existing campus database before deploying this module.
-- Fresh databases should recreate from the assembled root schema.sql instead.
ALTER TABLE sys_account
    ADD COLUMN phone VARCHAR(64),
    ADD COLUMN email VARCHAR(128),
    ADD COLUMN avatar VARCHAR(255);

ALTER TABLE sys_role
    ADD COLUMN page_codes TEXT;

ALTER TABLE sys_pwd_reset_req
    ADD COLUMN reset_token_hash CHAR(64),
    ADD COLUMN attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN reset_expires_at DATETIME(3);
