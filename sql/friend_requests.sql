-- Lab 7: friend requests.
CREATE TABLE IF NOT EXISTS friend_requests
(
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    to_id   BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status  VARCHAR(10) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    date    TIMESTAMP   NOT NULL,
    CHECK (from_id <> to_id)
);