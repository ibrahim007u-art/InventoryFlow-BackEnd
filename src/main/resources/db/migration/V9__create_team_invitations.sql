CREATE TABLE team_invitations
(
    id BIGINT NOT NULL AUTO_INCREMENT,

    shop_id BIGINT NOT NULL,

    invited_name VARCHAR(100) NOT NULL,

    invited_email VARCHAR(150) NOT NULL,

    invited_role VARCHAR(30) NOT NULL,

    token_hash VARCHAR(64) NOT NULL,

    status VARCHAR(30) NOT NULL,

    invited_by_user_id BIGINT NOT NULL,

    message VARCHAR(500) NULL,

    expires_at DATETIME NOT NULL,

    accepted_at DATETIME NULL,

    declined_at DATETIME NULL,

    cancelled_at DATETIME NULL,

    created_user_id BIGINT NULL,

    created_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at DATETIME NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_team_invitations_token_hash
        UNIQUE (token_hash),

    CONSTRAINT fk_team_invitations_shop
        FOREIGN KEY (shop_id)
            REFERENCES shops (id)
            ON UPDATE RESTRICT
            ON DELETE RESTRICT,

    CONSTRAINT fk_team_invitations_invited_by
        FOREIGN KEY (invited_by_user_id)
            REFERENCES app_users (id)
            ON UPDATE RESTRICT
            ON DELETE RESTRICT,

    CONSTRAINT fk_team_invitations_created_user
        FOREIGN KEY (created_user_id)
            REFERENCES app_users (id)
            ON UPDATE RESTRICT
            ON DELETE RESTRICT,

    CONSTRAINT chk_team_invitations_role
        CHECK (
            invited_role IN ('ADMIN', 'STAFF')
            ),

    CONSTRAINT chk_team_invitations_status
        CHECK (
            status IN (
                       'PENDING',
                       'ACCEPTED',
                       'DECLINED',
                       'EXPIRED',
                       'CANCELLED'
                )
            )
);

CREATE INDEX idx_team_invitations_shop
    ON team_invitations (shop_id);

CREATE INDEX idx_team_invitations_email
    ON team_invitations (invited_email);

CREATE INDEX idx_team_invitations_status
    ON team_invitations (status);

CREATE INDEX idx_team_invitations_role
    ON team_invitations (invited_role);

CREATE INDEX idx_team_invitations_invited_by
    ON team_invitations (invited_by_user_id);

CREATE INDEX idx_team_invitations_created_user
    ON team_invitations (created_user_id);

CREATE INDEX idx_team_invitations_shop_status
    ON team_invitations (shop_id, status);

CREATE INDEX idx_team_invitations_shop_role
    ON team_invitations (shop_id, invited_role);

CREATE INDEX idx_team_invitations_shop_email
    ON team_invitations (shop_id, invited_email);