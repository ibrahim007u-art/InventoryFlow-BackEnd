CREATE TABLE owner_invitations
(
    id BIGINT NOT NULL AUTO_INCREMENT,

    request_id BIGINT NOT NULL,

    shop_id BIGINT NOT NULL,

    owner_user_id BIGINT NOT NULL,

    invited_email VARCHAR(150) NOT NULL,

    token_hash CHAR(64) NOT NULL,

    status VARCHAR(30) NOT NULL
        DEFAULT 'PENDING',

    expires_at DATETIME(6) NOT NULL,

    accepted_at DATETIME(6) NULL,

    declined_at DATETIME(6) NULL,

    cancelled_at DATETIME(6) NULL,

    created_by_user_id BIGINT NOT NULL,

    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_owner_invitations
        PRIMARY KEY (id),

    CONSTRAINT uk_owner_invitations_request
        UNIQUE (request_id),

    CONSTRAINT uk_owner_invitations_token_hash
        UNIQUE (token_hash),

    CONSTRAINT fk_owner_invitations_request
        FOREIGN KEY (request_id)
            REFERENCES owner_onboarding_requests (id),

    CONSTRAINT fk_owner_invitations_shop
        FOREIGN KEY (shop_id)
            REFERENCES shops (id),

    CONSTRAINT fk_owner_invitations_owner_user
        FOREIGN KEY (owner_user_id)
            REFERENCES app_users (id),

    CONSTRAINT fk_owner_invitations_created_by
        FOREIGN KEY (created_by_user_id)
            REFERENCES app_users (id)
);

CREATE INDEX idx_owner_invitations_shop
    ON owner_invitations (shop_id);

CREATE INDEX idx_owner_invitations_owner_user
    ON owner_invitations (owner_user_id);

CREATE INDEX idx_owner_invitations_email
    ON owner_invitations (invited_email);

CREATE INDEX idx_owner_invitations_status
    ON owner_invitations (status);

CREATE INDEX idx_owner_invitations_expires_at
    ON owner_invitations (expires_at);

CREATE INDEX idx_owner_invitations_created_by
    ON owner_invitations (created_by_user_id);