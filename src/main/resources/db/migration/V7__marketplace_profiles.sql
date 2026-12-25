ALTER TABLE users
    ADD COLUMN display_name VARCHAR(120) NULL,
    ADD COLUMN vendor_status VARCHAR(20) NOT NULL DEFAULT 'APPROVED';

ALTER TABLE users
    ADD CONSTRAINT chk_users_vendor_status CHECK (vendor_status IN ('PENDING', 'APPROVED', 'REJECTED'));

CREATE TABLE customer_addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    customer_id BIGINT NOT NULL,
    label VARCHAR(50) NOT NULL,
    recipient_name VARCHAR(120) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address_line VARCHAR(300) NOT NULL,
    city VARCHAR(80) NOT NULL,
    pincode VARCHAR(10) NOT NULL,
    default_address BIT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_customer_addresses_customer FOREIGN KEY (customer_id) REFERENCES users (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    INDEX idx_customer_addresses_customer (customer_id)
) ENGINE = InnoDB;

CREATE TABLE vendor_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    vendor_id BIGINT NOT NULL,
    store_name VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NULL,
    logo_url VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    commission_percent DECIMAL(5, 2) NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendor_profiles_vendor UNIQUE (vendor_id),
    CONSTRAINT fk_vendor_profiles_vendor FOREIGN KEY (vendor_id) REFERENCES users (id)
        ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT chk_vendor_profiles_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_vendor_profiles_commission CHECK (commission_percent >= 0 AND commission_percent <= 100)
) ENGINE = InnoDB;
