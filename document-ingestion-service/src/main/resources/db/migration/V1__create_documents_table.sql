CREATE TABLE documents (
    id               VARCHAR(36)  NOT NULL,
    filename         VARCHAR(512) NOT NULL,
    file_size        BIGINT       NOT NULL,
    mime_type        VARCHAR(255),
    chunk_count      INTEGER      NOT NULL,
    status           VARCHAR(50)  NOT NULL,
    upload_timestamp TIMESTAMP    NOT NULL,
    CONSTRAINT pk_documents PRIMARY KEY (id)
);
