CREATE TABLE links (
    code       VARCHAR(32)  PRIMARY KEY,
    target_url VARCHAR(2048) NOT NULL,
    owner_id   VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ,
    active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE transitions (
    id          BIGSERIAL   PRIMARY KEY,
    request_id  VARCHAR(255) NOT NULL,
    link_id     VARCHAR(32)  NOT NULL,
    occurred_at TIMESTAMPTZ  NOT NULL,
    source      VARCHAR(32)  NOT NULL,
    device      VARCHAR(32)  NOT NULL
);

CREATE INDEX idx_transitions_link_occurred ON transitions (link_id, occurred_at);
