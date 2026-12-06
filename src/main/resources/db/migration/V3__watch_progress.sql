CREATE TABLE watch_progress (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    media_item_id    BIGINT NOT NULL REFERENCES media_item (id) ON DELETE CASCADE,
    file_name        VARCHAR(255) NOT NULL,
    position_seconds DOUBLE PRECISION NOT NULL,
    duration_seconds DOUBLE PRECISION NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE UNIQUE INDEX uq_watch_progress_user_item_file
    ON watch_progress (user_id, media_item_id, file_name);

CREATE INDEX idx_watch_progress_user_updated
    ON watch_progress (user_id, updated_at DESC);
