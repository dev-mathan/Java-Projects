-- Create folders table
CREATE TABLE folders (
    id UUID PRIMARY KEY,
    folder_name VARCHAR(255) NOT NULL,
    user_id UUID NOT NULL,
    parent_folder_id UUID,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,

    CONSTRAINT fk_folders_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT fk_folders_parent
        FOREIGN KEY (parent_folder_id)
        REFERENCES folders(id)
);

-- Add folder reference to files table
ALTER TABLE files
ADD COLUMN folder_id UUID;

ALTER TABLE files
ADD CONSTRAINT fk_files_folder
FOREIGN KEY (folder_id)
REFERENCES folders(id);