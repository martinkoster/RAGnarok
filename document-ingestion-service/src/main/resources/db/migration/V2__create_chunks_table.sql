CREATE TABLE chunks (
    id          VARCHAR(36) NOT NULL,
    document_id VARCHAR(36) NOT NULL,
    chunk_index INTEGER     NOT NULL,
    content     TEXT        NOT NULL,
    created_at  TIMESTAMP   NOT NULL,
    CONSTRAINT pk_chunks PRIMARY KEY (id),
    CONSTRAINT fk_chunks_document FOREIGN KEY (document_id) REFERENCES documents (id)
);

CREATE INDEX idx_chunks_document_id ON chunks (document_id);
