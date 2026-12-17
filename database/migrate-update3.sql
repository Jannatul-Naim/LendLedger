-- =====================================================================
--  LendLedger - upgrade an UPDATE 2 database to UPDATE 3
--
--  Only needed if you created the tables with the Update 2 scripts and want
--  to keep your data. Run it ONCE (MySQL Workbench or the mysql command line).
--  Alternatives: re-run schema.sql + sample-data.sql (resets the data), or just
--  start the backend - Hibernate "ddl-auto=update" adds the new tables itself.
--
--  Update 3 only ADDS tables; nothing existing is changed.
-- =====================================================================
SET NAMES utf8mb4;
USE lendledger;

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
