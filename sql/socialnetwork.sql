-- Lab 5: database socialnetwork

CREATE TABLE IF NOT EXISTS users (
                                     id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     first_name VARCHAR NOT NULL,
                                     last_name  VARCHAR NOT NULL
);

-- id1 and id2 point to users; ON DELETE CASCADE removes the friendships of a deleted user.
-- CHECK (id1 < id2): a friendship is stored once, with the smaller ID first.
CREATE TABLE IF NOT EXISTS friendships (
                                           id1          BIGINT    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    id2          BIGINT    NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    friends_from TIMESTAMP NOT NULL,
    PRIMARY KEY (id1, id2),
    CHECK (id1 < id2)
    );