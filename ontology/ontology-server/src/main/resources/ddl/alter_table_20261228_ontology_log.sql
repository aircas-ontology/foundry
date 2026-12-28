CREATE TABLE IF NOT EXISTS ontology.ontology_log (
    id BIGSERIAL PRIMARY KEY,
    source_type VARCHAR(20) NOT NULL,
    resource_type VARCHAR(32),
    operation_name VARCHAR(150) NOT NULL,
    user_id INTEGER,
    username VARCHAR(100),
    operator_role VARCHAR(50),
    space_id INTEGER,
    request_id VARCHAR(64),
    request_uri VARCHAR(500),
    request_params TEXT,
    status VARCHAR(16) NOT NULL,
    message VARCHAR(500),
    duration_ms BIGINT,
    client_ip VARCHAR(64),
    create_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ontology_log_create_time
    ON ontology.ontology_log(create_time);

CREATE INDEX IF NOT EXISTS idx_ontology_log_user_id
    ON ontology.ontology_log(user_id);

CREATE INDEX IF NOT EXISTS idx_ontology_log_space_id
    ON ontology.ontology_log(space_id);

CREATE INDEX IF NOT EXISTS idx_ontology_log_source_type
    ON ontology.ontology_log(source_type);

CREATE INDEX IF NOT EXISTS idx_ontology_log_operation_name
    ON ontology.ontology_log(operation_name);

CREATE INDEX IF NOT EXISTS idx_ontology_log_status
    ON ontology.ontology_log(status);
