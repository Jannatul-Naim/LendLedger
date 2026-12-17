-- =====================================================================
--  LendLedger - MySQL 8 schema (Updates 1, 2 and 3)
--  Matches the JPA entities in lendledger-backend/src/main/java/com/lendledger/entity
--
--  Run:   mysql -u root -p < database/schema.sql
--  (Optional - with spring.jpa.hibernate.ddl-auto=update the backend creates
--   the same tables itself. Running this script first is the "clean" way.)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS lendledger
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- the scripts contain non-ASCII text (the Taka sign), so talk to MySQL in UTF-8
SET NAMES utf8mb4;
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
    last_reminder_date DATE       NULL,                  -- Update 2: last day a reminder was sent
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

-- =====================================================================
--  UPDATE 2 tables
-- =====================================================================

-- ---------------------------------------------------------------------
-- repayments  (entity: Repayment) - history of money repayments.
-- money_transactions.paid_amount is always the SUM of these rows.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS repayments (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    created_at     DATETIME(6)    NOT NULL,
    updated_at     DATETIME(6)    NOT NULL,
    transaction_id BIGINT         NOT NULL,
    amount         DECIMAL(15, 2) NOT NULL,
    paid_date      DATE           NOT NULL,
    note           VARCHAR(500)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_repayments_transaction FOREIGN KEY (transaction_id)
        REFERENCES money_transactions (id) ON DELETE CASCADE,
    CONSTRAINT chk_repayment_positive CHECK (amount > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- notifications  (entity: Notification) - what the bell icon shows
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    recipient_id BIGINT       NOT NULL,
    type         VARCHAR(30)  NOT NULL,              -- CONFIRMATION_REQUEST | REPAYMENT | OVERDUE | ...
    title        VARCHAR(150) NOT NULL,
    message      VARCHAR(500) NOT NULL,
    link         VARCHAR(255) NULL,                  -- frontend route, e.g. /transactions/3
    read_at      DATETIME(6)  NULL,                  -- NULL = unread
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notifications_recipient (recipient_id, created_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- push_subscriptions  (entity: PushSubscription) - browsers that get Web Push
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS push_subscriptions (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    user_id    BIGINT       NOT NULL,
    endpoint   VARCHAR(500) NOT NULL,
    p256dh     VARCHAR(255) NOT NULL,
    auth       VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_push_subscriptions_endpoint UNIQUE (endpoint),
    CONSTRAINT fk_push_subscriptions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- chat_messages  (entity: ChatMessage)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS chat_messages (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    sender_id    BIGINT        NOT NULL,
    recipient_id BIGINT        NOT NULL,
    content      VARCHAR(1000) NOT NULL,
    read_at      DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_chat_sender    FOREIGN KEY (sender_id)    REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_recipient FOREIGN KEY (recipient_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_chat_pair (sender_id, recipient_id, created_at)
) ENGINE = InnoDB;

-- =====================================================================
--  UPDATE 3 tables - expense groups
-- =====================================================================

-- ---------------------------------------------------------------------
-- expense_groups  (entity: ExpenseGroup) - a trip, a flat, a project team ...
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS expense_groups (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    owner_id    BIGINT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_expense_groups_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- group_members  (entity: GroupMember) - who is in which group
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS group_members (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,                 -- = when the user joined
    updated_at DATETIME(6) NOT NULL,
    group_id   BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_group_members UNIQUE (group_id, user_id),
    CONSTRAINT fk_group_members_group FOREIGN KEY (group_id) REFERENCES expense_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_members_user  FOREIGN KEY (user_id)  REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- group_expenses  (entity: GroupExpense) - one bill paid by one member
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS group_expenses (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    created_at    DATETIME(6)    NOT NULL,
    updated_at    DATETIME(6)    NOT NULL,
    group_id      BIGINT         NOT NULL,
    paid_by_id    BIGINT         NOT NULL,
    created_by_id BIGINT         NOT NULL,
    description   VARCHAR(150)   NOT NULL,
    amount        DECIMAL(15, 2) NOT NULL,
    expense_date  DATE           NOT NULL,
    split_type    VARCHAR(20)    NOT NULL,           -- EQUAL | EXACT | PERCENTAGE | SHARES
    note          VARCHAR(500)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_group_expenses_group      FOREIGN KEY (group_id)      REFERENCES expense_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_expenses_paid_by    FOREIGN KEY (paid_by_id)    REFERENCES users (id),
    CONSTRAINT fk_group_expenses_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_group_expenses_group (group_id, expense_date)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- expense_shares  (entity: ExpenseShare) - each person's part of an expense.
-- The shares of one expense always add up to its amount.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS expense_shares (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    created_at  DATETIME(6)    NOT NULL,
    updated_at  DATETIME(6)    NOT NULL,
    expense_id  BIGINT         NOT NULL,
    user_id     BIGINT         NOT NULL,
    amount      DECIMAL(15, 2) NOT NULL,
    split_value DECIMAL(15, 4) NULL,                 -- the typed percent / weight / amount (NULL for EQUAL)
    PRIMARY KEY (id),
    CONSTRAINT fk_expense_shares_expense FOREIGN KEY (expense_id) REFERENCES group_expenses (id) ON DELETE CASCADE,
    CONSTRAINT fk_expense_shares_user    FOREIGN KEY (user_id)    REFERENCES users (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- group_settlements  (entity: GroupSettlement) - "A paid B back" (amount only)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS group_settlements (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    created_at    DATETIME(6)    NOT NULL,
    updated_at    DATETIME(6)    NOT NULL,
    group_id      BIGINT         NOT NULL,
    from_user_id  BIGINT         NOT NULL,
    to_user_id    BIGINT         NOT NULL,
    created_by_id BIGINT         NOT NULL,
    amount        DECIMAL(15, 2) NOT NULL,
    settled_date  DATE           NOT NULL,
    note          VARCHAR(500)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_group_settlements_group      FOREIGN KEY (group_id)      REFERENCES expense_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_group_settlements_from       FOREIGN KEY (from_user_id)  REFERENCES users (id),
    CONSTRAINT fk_group_settlements_to         FOREIGN KEY (to_user_id)    REFERENCES users (id),
    CONSTRAINT fk_group_settlements_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_group_settlements_group (group_id, settled_date)
) ENGINE = InnoDB;
