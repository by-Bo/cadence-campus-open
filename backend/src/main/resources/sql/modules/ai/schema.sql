-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_knowledge_chunk (
    id VARCHAR(64) PRIMARY KEY,
    guide_version_id VARCHAR(64) NOT NULL,
    section_anchor VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    visible_roles TEXT NOT NULL,
    effective_from DATETIME(3),
    effective_to DATETIME(3),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (guide_version_id, section_anchor),
    FOREIGN KEY (guide_version_id) REFERENCES portal_guide_version(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_qa_log (
    id VARCHAR(64) PRIMARY KEY,
    account_id VARCHAR(64) NOT NULL,
    session_id VARCHAR(64) NOT NULL,
    question_redacted TEXT NOT NULL,
    answer_redacted TEXT,
    citations_json TEXT,
    mode VARCHAR(32) NOT NULL,
    trace_id VARCHAR(64),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_qa_feedback (
    id VARCHAR(64) PRIMARY KEY,
    qa_id VARCHAR(64) NOT NULL,
    account_id VARCHAR(64) NOT NULL,
    rating VARCHAR(32) NOT NULL,
    comment_redacted TEXT,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (qa_id, account_id),
    FOREIGN KEY (qa_id) REFERENCES ai_qa_log(id),
    FOREIGN KEY (account_id) REFERENCES sys_account(id)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_eval_case (
    id VARCHAR(64) PRIMARY KEY,
    case_code VARCHAR(64) NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    question TEXT NOT NULL,
    expected_json TEXT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (case_code)
);

-- Owner: ai
CREATE TABLE IF NOT EXISTS ai_eval_run (
    id VARCHAR(64) PRIMARY KEY,
    case_id VARCHAR(64) NOT NULL,
    run_id VARCHAR(64) NOT NULL,
    passed BOOLEAN NOT NULL,
    result_json TEXT NOT NULL,
    model_version VARCHAR(128),
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (run_id, case_id),
    FOREIGN KEY (case_id) REFERENCES ai_eval_case(id)
);
