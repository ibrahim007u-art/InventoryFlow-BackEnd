CREATE TABLE refresh_sessions (
                                  id BIGINT NOT NULL AUTO_INCREMENT,

                                  user_id BIGINT NOT NULL,

                                  token_hash CHAR(64) NOT NULL,

                                  expires_at DATETIME NOT NULL,

                                  revoked_at DATETIME NULL,

                                  replaced_by_session_id BIGINT NULL,

                                  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  last_used_at DATETIME NULL,

                                  user_agent VARCHAR(500) NULL,

                                  ip_address VARCHAR(45) NULL,

                                  PRIMARY KEY (id),

                                  CONSTRAINT uk_refresh_sessions_token_hash
                                      UNIQUE (token_hash),

                                  CONSTRAINT fk_refresh_sessions_user
                                      FOREIGN KEY (user_id)
                                          REFERENCES app_users (id)
                                          ON DELETE CASCADE
);

ALTER TABLE refresh_sessions
    ADD CONSTRAINT fk_refresh_sessions_replacement
        FOREIGN KEY (replaced_by_session_id)
            REFERENCES refresh_sessions (id)
            ON DELETE SET NULL;

CREATE INDEX idx_refresh_sessions_user_id
    ON refresh_sessions (user_id);

CREATE INDEX idx_refresh_sessions_expires_at
    ON refresh_sessions (expires_at);

CREATE INDEX idx_refresh_sessions_active_lookup
    ON refresh_sessions (
                         user_id,
                         revoked_at,
                         expires_at
        );