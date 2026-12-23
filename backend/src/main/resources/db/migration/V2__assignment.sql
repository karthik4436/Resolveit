ALTER TABLE tickets ADD COLUMN assignee_id BIGINT NULL, ADD FOREIGN KEY (assignee_id) REFERENCES users(id);
