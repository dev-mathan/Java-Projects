
CREATE TABLE public_file_shares (
    id UUID PRIMARY KEY,
    file_id UUID NOT NULL,
    owner_id UUID NOT NULL,
    share_token VARCHAR(100) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_public_share_file
        FOREIGN KEY (file_id) REFERENCES files(id),

    CONSTRAINT fk_public_share_owner
        FOREIGN KEY (owner_id) REFERENCES users(id)
);

CREATE INDEX idx_public_share_token
    ON public_file_shares(share_token);
