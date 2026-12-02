-- =====================================================================
--  LendLedger - MySQL 8 schema (Update 1)
--  Matches the JPA entities in lendledger-backend/src/main/java/com/lendledger/entity
--
--  Run:   mysql -u root -p < database/schema.sql
--  (Optional - with spring.jpa.hibernate.ddl-auto=update the backend creates
--   the same tables itself. Running this script first is the "clean" way.)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS lendledger
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE lendledger;

-- ---------------------------------------------------------------------
-- users  (entity: User extends BaseEntity)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    full_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(150) NOT NULL,
    phone             VARCHAR(20)  NULL,
    password          VARCHAR(100) NOT NULL,              -- BCrypt hash
    role              VARCHAR(20)  NOT NULL,              -- USER | ADMIN
    profile_photo_url VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_phone UNIQUE (phone)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- contacts  (entity: Contact)
-- owner_id       = whose address book this contact is in
-- linked_user_id = registered user with the same phone/email (optional)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS contacts (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    owner_id       BIGINT       NOT NULL,
    name           VARCHAR(100) NOT NULL,
    phone          VARCHAR(20)  NULL,
    email          VARCHAR(150) NULL,
    note           VARCHAR(500) NULL,
    linked_user_id BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_contacts_owner       FOREIGN KEY (owner_id)       REFERENCES users (id),
    CONSTRAINT fk_contacts_linked_user FOREIGN KEY (linked_user_id) REFERENCES users (id),
    INDEX idx_contacts_owner_name (owner_id, name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- transactions  (abstract entity: Transaction - JOINED inheritance parent)
-- tx_type is the discriminator: MONEY | ITEM
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transactions (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    tx_type          VARCHAR(10)  NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    owner_id         BIGINT       NOT NULL,
    contact_id       BIGINT       NOT NULL,
    direction        VARCHAR(10)  NOT NULL,              -- LEND | BORROW
    status           VARCHAR(30)  NOT NULL,              -- PENDING_CONFIRMATION | ACTIVE | ...
    transaction_date DATE         NOT NULL,
    due_date         DATE         NULL,                  -- due date / expected return date
    note             VARCHAR(500) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_transactions_owner   FOREIGN KEY (owner_id)   REFERENCES users (id),
    CONSTRAINT fk_transactions_contact FOREIGN KEY (contact_id) REFERENCES contacts (id),
    INDEX idx_transactions_owner_date (owner_id, transaction_date),
    INDEX idx_transactions_owner_status (owner_id, status)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- money_transactions  (entity: MoneyTransaction extends Transaction)
-- Same id as the parent row in "transactions".
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS money_transactions (
    id          BIGINT         NOT NULL,
    amount      DECIMAL(15, 2) NOT NULL,
    paid_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    CONSTRAINT fk_money_transactions_parent FOREIGN KEY (id) REFERENCES transactions (id) ON DELETE CASCADE,
    CONSTRAINT chk_money_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_money_paid_range CHECK (paid_amount >= 0 AND paid_amount <= amount)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- item_transactions  (entity: ItemTransaction extends Transaction)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item_transactions (
    id                 BIGINT       NOT NULL,
    item_name          VARCHAR(100) NOT NULL,
    description        VARCHAR(500) NULL,
    photo_url          VARCHAR(255) NULL,
    condition_given    VARCHAR(20)  NOT NULL,            -- NEW | GOOD | FAIR | DAMAGED
    condition_returned VARCHAR(20)  NULL,
    returned_date      DATE         NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_item_transactions_parent FOREIGN KEY (id) REFERENCES transactions (id) ON DELETE CASCADE
) ENGINE = InnoDB;
