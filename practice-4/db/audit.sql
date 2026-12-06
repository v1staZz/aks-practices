BEGIN;

CREATE TABLE change_log (
    event_id varchar(36) PRIMARY KEY,
    logged_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    operation varchar(10) NOT NULL CHECK (operation IN ('CREATE', 'UPDATE', 'DELETE')),
    entity_type varchar(10) NOT NULL CHECK (entity_type IN ('TEAM', 'TICKET')),
    entity_id bigint NOT NULL CHECK (entity_id > 0),
    payload text NOT NULL
);

CREATE INDEX change_log_entity_idx ON change_log(entity_type, entity_id, logged_at);

COMMIT;
