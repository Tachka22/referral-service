CREATE TABLE users (
    id UUID PRIMARY KEY,
    login TEXT NOT NULL UNIQUE CHECK (btrim(login) <> ''),
    referral_code VARCHAR(8) NOT NULL UNIQUE
        CHECK (referral_code ~ '^[A-Z0-9]{8}$'),
    invited_by_id UUID REFERENCES users(id),
    CHECK (invited_by_id <> id)
);

CREATE TABLE friendships (
    first_user_id  UUID NOT NULL REFERENCES users(id),
    second_user_id UUID NOT NULL REFERENCES users(id),
    PRIMARY KEY (first_user_id, second_user_id),
    CHECK (first_user_id < second_user_id)
);