CREATE TABLE outbox_events(
                              event_id UUID PRIMARY KEY,
                              topic VARCHAR(128) NOT NULL,
                              message_key VARCHAR(256) NOT NULL,
                              payload JSONB NOT NULL,
                              created_at TIMESTAMPTZ NOT NULL,
                              published_at TIMESTAMPTZ,
                              attempts INT DEFAULT 0 NOT NULL CHECK ( attempts >= 0 ),
                              next_attempt_at TIMESTAMPTZ NOT NULL,
                              last_error TEXT
);

CREATE INDEX idx_outbox_pending
    ON outbox_events (next_attempt_at, created_at) WHERE published_at IS NULL;

