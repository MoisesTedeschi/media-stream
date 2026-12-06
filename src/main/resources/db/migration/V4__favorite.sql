CREATE TABLE favorite (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    media_item_id BIGINT NOT NULL REFERENCES media_item (id) ON DELETE CASCADE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_favorite_user_item UNIQUE (user_id, media_item_id)
);

CREATE INDEX idx_favorite_user_created ON favorite (user_id, created_at DESC);
