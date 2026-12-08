-- Owner: space
CREATE TABLE IF NOT EXISTS space_node (
    id VARCHAR(64) PRIMARY KEY,
    space_code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    node_type VARCHAR(16) NOT NULL,
    parent_id VARCHAR(64),
    building_code VARCHAR(32),
    floor_no INT,
    room_number VARCHAR(16),
    capacity INT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(64),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(64),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (space_code),
    FOREIGN KEY (parent_id) REFERENCES space_node(id),
    CHECK (capacity IS NULL OR capacity >= 0)
);
