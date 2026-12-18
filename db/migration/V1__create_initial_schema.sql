CREATE TABLE users (
    id UUID PRIMARY KEY,
    login TEXT NOT NULL UNIQUE CHECK (btrim(login) <> ''),
    referral_code VARCHAR(8) NOT NULL UNIQUE CHECK (referral_code ~ '^[A-Z0-9]{8}$'),
    invited_by_id UUID REFERENCES users(id) CHECK (invited_by_id <> id)
);

CREATE TABLE friend_requests (
    id UUID PRIMARY KEY,
    sender_id UUID NOT NULL REFERENCES users(id),
    recipient_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(10) NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending', 'accepted', 'rejected', 'cancelled')),
    CHECK (sender_id <> recipient_id)
);

CREATE UNIQUE INDEX uq_friend_requests_pending_pair
    ON friend_requests (LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id))
    WHERE status = 'pending';

CREATE TABLE friendships (
    first_user_id UUID NOT NULL REFERENCES users(id),
    second_user_id UUID NOT NULL REFERENCES users(id),
    PRIMARY KEY (first_user_id, second_user_id),
    CHECK (first_user_id < second_user_id)
);
