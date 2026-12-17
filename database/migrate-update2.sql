-- =====================================================================
--  LendLedger - upgrade an UPDATE 1 database to UPDATE 2
--
--  Only needed if you created the tables with the Update 1 scripts and want
--  to keep your data. Run it ONCE (MySQL Workbench or the mysql command line).
--  Alternatives: re-run schema.sql + sample-data.sql (resets the data), or just
--  start the backend - Hibernate "ddl-auto=update" adds the new tables/column itself.
-- =====================================================================
-- the scripts contain non-ASCII text (the Taka sign), so talk to MySQL in UTF-8
SET NAMES utf8mb4;
USE lendledger;

ALTER TABLE transactions ADD COLUMN last_reminder_date DATE NULL;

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
