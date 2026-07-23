CREATE TABLE owner_onboarding_requests
(
    id BIGINT NOT NULL AUTO_INCREMENT,

    request_reference VARCHAR(30) NOT NULL,

    shop_name VARCHAR(150) NOT NULL,

    owner_name VARCHAR(100) NOT NULL,

    owner_email VARCHAR(150) NOT NULL,

    phone VARCHAR(20) NOT NULL,

    business_type VARCHAR(100) NOT NULL,

    address VARCHAR(500) NOT NULL,

    message VARCHAR(1000) NULL,

    registration_source VARCHAR(40) NOT NULL
        DEFAULT 'WEBSITE',

    status VARCHAR(30) NOT NULL
        DEFAULT 'PENDING',

    reviewed_by_user_id BIGINT NULL,

    reviewed_at DATETIME(6) NULL,

    rejection_reason VARCHAR(500) NULL,

    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    updated_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_owner_onboarding_requests
        PRIMARY KEY (id),

    CONSTRAINT uk_owner_onboarding_requests_reference
        UNIQUE (request_reference),

    CONSTRAINT fk_owner_onboarding_requests_reviewed_by
        FOREIGN KEY (reviewed_by_user_id)
            REFERENCES app_users (id)
            ON DELETE SET NULL
);

CREATE INDEX idx_owner_onboarding_requests_email
    ON owner_onboarding_requests (owner_email);

CREATE INDEX idx_owner_onboarding_requests_shop_name
    ON owner_onboarding_requests (shop_name);

CREATE INDEX idx_owner_onboarding_requests_status
    ON owner_onboarding_requests (status);

CREATE INDEX idx_owner_onboarding_requests_source
    ON owner_onboarding_requests (registration_source);

CREATE INDEX idx_owner_onboarding_requests_created_at
    ON owner_onboarding_requests (created_at);

CREATE INDEX idx_owner_onboarding_requests_reviewed_by
    ON owner_onboarding_requests (reviewed_by_user_id);