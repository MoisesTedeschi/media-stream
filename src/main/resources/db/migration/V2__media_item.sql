CREATE TABLE media_item (
    id               BIGSERIAL PRIMARY KEY,
    type             VARCHAR(20)  NOT NULL,
    title            VARCHAR(500) NOT NULL,
    path             VARCHAR(1000) NOT NULL UNIQUE,
    year             INTEGER,
    size_bytes       BIGINT,
    mtime            TIMESTAMP WITH TIME ZONE,
    duration_seconds INTEGER,
    resolution       VARCHAR(100),
    codec            VARCHAR(100)
);

CREATE INDEX idx_media_item_type ON media_item (type);
