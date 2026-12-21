CREATE TABLE idempotencies
(
    student_id      UUID                             NOT NULL,
    assignment_id   UUID                             NOT NULL,
    idempotency_key UUID                             NOT NULL,
    request_hash    VARCHAR(64)                      NOT NULL,
    submission_id   UUID REFERENCES submissions (id) NOT NULL,
    response_status SMALLINT                         NOT NULL,
    response_body   TEXT                             NOT NULL,
    created_at      TIMESTAMPTZ                      NOT NULL,
    PRIMARY KEY (student_id, assignment_id, idempotency_key)
);
