CREATE TABLE file_shares (
    id UUID PRIMARY KEY,
    file_id UUID NOT NULL,
    owner_id UUID NOT NULL,
    shared_with_id UUID NOT NULL,
    permission VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_file_shares_file
        FOREIGN KEY (file_id) REFERENCES files(id),

    CONSTRAINT fk_file_shares_owner
        FOREIGN KEY (owner_id) REFERENCES users(id),

    CONSTRAINT fk_file_shares_receiver
        FOREIGN KEY (shared_with_id) REFERENCES users(id),

    CONSTRAINT uk_file_share
        UNIQUE (file_id, shared_with_id),

    CONSTRAINT chk_file_share_permission
        CHECK (permission IN ('VIEW', 'DOWNLOAD')),

    CONSTRAINT chk_file_share_self
        CHECK (owner_id <> shared_with_id)
);