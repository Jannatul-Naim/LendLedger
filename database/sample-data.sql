-- =====================================================================
--  LendLedger - sample data (Updates 1, 2 and 3)
--
--  Run AFTER schema.sql:   mysql -u root -p lendledger < database/sample-data.sql
--  WARNING: this script first EMPTIES all LendLedger tables.
--
--  Login accounts:
--    admin@lendledger.com / admin123     (ADMIN)
--    rahim@example.com    / password123  (USER - has most of the sample records)
--    karim@example.com    / password123  (USER - linked to Rahim: shared records, notifications, chat)
--    nusrat@example.com   / password123  (USER)
--    tanvir@example.com   / password123  (USER - member of the "Cox's Bazar Trip" group)
--
--  Dates are relative to today (CURDATE()), so "overdue" stays overdue
--  no matter when you run the script.
-- =====================================================================

-- the scripts contain non-ASCII text (the Taka sign), so talk to MySQL in UTF-8
SET NAMES utf8mb4;
USE lendledger;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE group_settlements;
TRUNCATE TABLE expense_shares;
TRUNCATE TABLE group_expenses;
TRUNCATE TABLE group_members;
TRUNCATE TABLE expense_groups;
TRUNCATE TABLE chat_messages;
TRUNCATE TABLE push_subscriptions;
TRUNCATE TABLE notifications;
TRUNCATE TABLE repayments;
TRUNCATE TABLE item_transactions;
TRUNCATE TABLE money_transactions;
TRUNCATE TABLE transactions;
TRUNCATE TABLE contacts;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- Users  (passwords are BCrypt hashes)
-- ---------------------------------------------------------------------
INSERT INTO users (id, created_at, updated_at, full_name, email, phone, password, role, profile_photo_url) VALUES
(1, NOW(), NOW(), 'System Admin', 'admin@lendledger.com', NULL,
    '$2a$10$zSsgIF0QSyXzdq4iSpD3RO2J9eJPxbtpXO8BjF00x9Vwkxw0/5mYq', 'ADMIN', NULL),
(2, NOW(), NOW(), 'Rahim Uddin', 'rahim@example.com', '01711000001',
    '$2a$10$0/KAg61YtzToEZajF9Gece2trxT6qZ7CCM5LqSIv19BsEWE.iCnf2', 'USER', NULL),
(3, NOW(), NOW(), 'Karim Hossain', 'karim@example.com', '01711000002',
    '$2a$10$0/KAg61YtzToEZajF9Gece2trxT6qZ7CCM5LqSIv19BsEWE.iCnf2', 'USER', NULL),
(4, NOW(), NOW(), 'Nusrat Jahan', 'nusrat@example.com', '01711000003',
    '$2a$10$0/KAg61YtzToEZajF9Gece2trxT6qZ7CCM5LqSIv19BsEWE.iCnf2', 'USER', NULL),
(5, NOW(), NOW(), 'Tanvir Ahmed', 'tanvir@example.com', '01911000005',
    '$2a$10$0/KAg61YtzToEZajF9Gece2trxT6qZ7CCM5LqSIv19BsEWE.iCnf2', 'USER', NULL);

-- ---------------------------------------------------------------------
-- Contacts
-- Rahim's address book: Karim and Tanvir (registered -> linked), Sadia (not registered)
-- Karim's address book: Rahim (linked)
-- ---------------------------------------------------------------------
INSERT INTO contacts (id, created_at, updated_at, owner_id, name, phone, email, note, linked_user_id) VALUES
(1, NOW(), NOW(), 2, 'Karim Hossain', '01711000002', 'karim@example.com', 'University friend', 3),
(2, NOW(), NOW(), 2, 'Sadia Akter',   '01811000004', 'sadia@example.com', 'Neighbour',         NULL),
(3, NOW(), NOW(), 2, 'Tanvir Ahmed',  '01911000005', NULL,                'Office colleague',  5),
(4, NOW(), NOW(), 3, 'Rahim Uddin',   '01711000001', 'rahim@example.com', NULL,                2),
(5, NOW(), NOW(), 3, 'Shuvo Das',     '01611000006', NULL,                'Cousin',            NULL);

-- ---------------------------------------------------------------------
-- Transactions (parent rows) - JOINED inheritance:
-- every row here has ONE matching row in money_transactions OR item_transactions.
-- ---------------------------------------------------------------------
INSERT INTO transactions (id, tx_type, created_at, updated_at, owner_id, contact_id, direction, status,
                          transaction_date, due_date, note) VALUES
-- Rahim's money records
(1, 'MONEY', NOW(), NOW(), 2, 2, 'LEND',   'ACTIVE',               CURDATE() - INTERVAL 10 DAY, CURDATE() + INTERVAL 20 DAY, 'For her sister''s admission fee'),
(2, 'MONEY', NOW(), NOW(), 2, 3, 'BORROW', 'PARTIALLY_PAID',       CURDATE() - INTERVAL 40 DAY, CURDATE() + INTERVAL 5 DAY,  'Lunch money for the month'),
(3, 'MONEY', NOW(), NOW(), 2, 1, 'LEND',   'PENDING_CONFIRMATION', CURDATE() - INTERVAL 2 DAY,  CURDATE() + INTERVAL 30 DAY, 'Waiting for Karim to confirm'),
(4, 'MONEY', NOW(), NOW(), 2, 2, 'LEND',   'OVERDUE',              CURDATE() - INTERVAL 60 DAY, CURDATE() - INTERVAL 15 DAY, 'Mobile recharge loan'),
(5, 'MONEY', NOW(), NOW(), 2, 3, 'LEND',   'SETTLED',              CURDATE() - INTERVAL 90 DAY, CURDATE() - INTERVAL 60 DAY, 'Paid back in full'),
-- Rahim's item records
(6, 'ITEM',  NOW(), NOW(), 2, 2, 'LEND',   'ACTIVE',               CURDATE() - INTERVAL 5 DAY,  CURDATE() + INTERVAL 9 DAY,  'For her trip to Sylhet'),
(7, 'ITEM',  NOW(), NOW(), 2, 3, 'BORROW', 'SETTLED',              CURDATE() - INTERVAL 30 DAY, CURDATE() - INTERVAL 10 DAY, NULL),
(8, 'ITEM',  NOW(), NOW(), 2, 1, 'BORROW', 'PENDING_CONFIRMATION', CURDATE() - INTERVAL 1 DAY,  CURDATE() + INTERVAL 14 DAY, 'Needed for the AOOP project'),
-- Karim's own record with Shuvo (Rahim cannot see this one - he is not part of it)
(9, 'MONEY', NOW(), NOW(), 3, 5, 'BORROW', 'ACTIVE',               CURDATE() - INTERVAL 3 DAY,  NULL,                        'Karim''s private record');

INSERT INTO money_transactions (id, amount, paid_amount) VALUES
(1, 5000.00,    0.00),
(2, 1200.00,  500.00),
(3, 2000.00,    0.00),
(4,  800.00,    0.00),
(5, 1500.00, 1500.00),
(9,  300.00,    0.00);

INSERT INTO item_transactions (id, item_name, description, photo_url, condition_given, condition_returned, returned_date) VALUES
(6, 'Canon EOS 200D Camera', 'With 18-55mm lens and charger', NULL, 'GOOD', NULL,   NULL),
(7, 'Java: How to Program',  'Deitel, 11th edition',          NULL, 'FAIR', 'FAIR', CURDATE() - INTERVAL 12 DAY),
(8, 'Arduino Uno Kit',       'Board, sensors and jumper wires', NULL, 'NEW', NULL,   NULL);

-- =====================================================================
--  UPDATE 2 sample data
-- =====================================================================

-- Repayment history - the sums match money_transactions.paid_amount above
-- (record 2: 300 + 200 = 500, record 5: 1000 + 500 = 1500).
INSERT INTO repayments (id, created_at, updated_at, transaction_id, amount, paid_date, note) VALUES
(1, NOW(), NOW(), 2,  300.00, CURDATE() - INTERVAL 25 DAY, 'First part, after salary'),
(2, NOW(), NOW(), 2,  200.00, CURDATE() - INTERVAL 7 DAY,  NULL),
(3, NOW(), NOW(), 5, 1000.00, CURDATE() - INTERVAL 75 DAY, NULL),
(4, NOW(), NOW(), 5,  500.00, CURDATE() - INTERVAL 62 DAY, 'Paid the rest');

-- Karim (user 3) was asked to confirm Rahim's two pending records (3 and 8).
INSERT INTO notifications (id, created_at, updated_at, recipient_id, type, title, message, link, read_at) VALUES
(1, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, 3, 'CONFIRMATION_REQUEST', 'Please confirm a record',
    'Rahim Uddin recorded that you borrowed ৳ 2,000.00 from them. Please confirm or reject it.', '/transactions/3', NULL),
(2, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, 3, 'CONFIRMATION_REQUEST', 'Please confirm a record',
    'Rahim Uddin recorded that you lent Arduino Uno Kit (NEW) to them. Please confirm or reject it.', '/transactions/8', NULL);

-- A short chat between Rahim (2) and Karim (3). The last message is unread by Karim.
INSERT INTO chat_messages (id, created_at, updated_at, sender_id, recipient_id, content, read_at) VALUES
(1, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, 2, 3, 'Hi Karim, I added the 2000 taka I gave you for the books.', NOW() - INTERVAL 2 DAY),
(2, NOW() - INTERVAL 2 DAY + INTERVAL 5 MINUTE, NOW() - INTERVAL 2 DAY, 3, 2, 'Thanks! I will confirm it tonight.', NOW() - INTERVAL 1 DAY),
(3, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, 2, 3, 'Also added the Arduino kit, I will return it after the project.', NULL);

-- =====================================================================
--  UPDATE 3 sample data - expense groups
-- =====================================================================

-- Group 1 "Cox's Bazar Trip" (owner Rahim): Rahim, Karim and Tanvir
--   Hotel   9000 paid by Rahim,  EQUAL       Rahim 3000 | Karim 3000 | Tanvir 3000
--   Dinner  2400 paid by Karim,  EXACT       Rahim 1000 | Karim  600 | Tanvir  800
--   Bus     3000 paid by Tanvir, PERCENTAGE  Rahim 1200 | Karim  900 | Tanvir  900  (40/30/30 %)
--   Tanvir already paid Rahim 1000 back.
--   Balances: Rahim +2800, Karim -2100, Tanvir -700
--   Settle up: Karim pays Rahim 2100, Tanvir pays Rahim 700
-- Group 2 "AOOP project snacks" (owner Karim): Karim and Rahim - already settled.
INSERT INTO expense_groups (id, created_at, updated_at, name, description, owner_id) VALUES
(1, NOW() - INTERVAL 21 DAY, NOW() - INTERVAL 21 DAY, 'Cox''s Bazar Trip', '3 days at the beach in November', 2),
(2, NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 8 DAY,  'AOOP project snacks', 'Tea, snacks and printing for the project team', 3);

INSERT INTO group_members (id, created_at, updated_at, group_id, user_id) VALUES
(1, NOW() - INTERVAL 21 DAY, NOW() - INTERVAL 21 DAY, 1, 2),
(2, NOW() - INTERVAL 21 DAY, NOW() - INTERVAL 21 DAY, 1, 3),
(3, NOW() - INTERVAL 21 DAY, NOW() - INTERVAL 21 DAY, 1, 5),
(4, NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 8 DAY,  2, 3),
(5, NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 8 DAY,  2, 2);

INSERT INTO group_expenses (id, created_at, updated_at, group_id, paid_by_id, created_by_id, description, amount,
                            expense_date, split_type, note) VALUES
(1, NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 20 DAY, 1, 2, 2, 'Hotel (2 nights)', 9000.00, CURDATE() - INTERVAL 20 DAY, 'EQUAL',      NULL),
(2, NOW() - INTERVAL 19 DAY, NOW() - INTERVAL 19 DAY, 1, 3, 3, 'Seafood dinner',   2400.00, CURDATE() - INTERVAL 19 DAY, 'EXACT',      'Rahim had the big lobster'),
(3, NOW() - INTERVAL 18 DAY, NOW() - INTERVAL 18 DAY, 1, 5, 5, 'Bus tickets',      3000.00, CURDATE() - INTERVAL 18 DAY, 'PERCENTAGE', 'Rahim took the business seat'),
(4, NOW() - INTERVAL 7 DAY,  NOW() - INTERVAL 7 DAY,  2, 3, 3, 'Snacks and printing', 500.00, CURDATE() - INTERVAL 7 DAY, 'EQUAL',     NULL);

INSERT INTO expense_shares (id, created_at, updated_at, expense_id, user_id, amount, split_value) VALUES
(1,  NOW(), NOW(), 1, 2, 3000.00, NULL),
(2,  NOW(), NOW(), 1, 3, 3000.00, NULL),
(3,  NOW(), NOW(), 1, 5, 3000.00, NULL),
(4,  NOW(), NOW(), 2, 2, 1000.00, 1000.0000),
(5,  NOW(), NOW(), 2, 3,  600.00,  600.0000),
(6,  NOW(), NOW(), 2, 5,  800.00,  800.0000),
(7,  NOW(), NOW(), 3, 2, 1200.00,   40.0000),
(8,  NOW(), NOW(), 3, 3,  900.00,   30.0000),
(9,  NOW(), NOW(), 3, 5,  900.00,   30.0000),
(10, NOW(), NOW(), 4, 3,  250.00, NULL),
(11, NOW(), NOW(), 4, 2,  250.00, NULL);

INSERT INTO group_settlements (id, created_at, updated_at, group_id, from_user_id, to_user_id, created_by_id, amount,
                               settled_date, note) VALUES
(1, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 10 DAY, 1, 5, 2, 5, 1000.00, CURDATE() - INTERVAL 10 DAY, 'First part'),
(2, NOW() - INTERVAL 6 DAY,  NOW() - INTERVAL 6 DAY,  2, 2, 3, 2,  250.00, CURDATE() - INTERVAL 6 DAY,  NULL);

-- Group notifications for Karim
INSERT INTO notifications (id, created_at, updated_at, recipient_id, type, title, message, link, read_at) VALUES
(3, NOW() - INTERVAL 21 DAY, NOW() - INTERVAL 21 DAY, 3, 'GROUP_ADDED', 'Added to a group',
    'Rahim Uddin added you to the group "Cox''s Bazar Trip".', '/groups/1', NOW() - INTERVAL 20 DAY),
(4, NOW() - INTERVAL 18 DAY, NOW() - INTERVAL 18 DAY, 3, 'GROUP_EXPENSE', 'New group expense',
    'Tanvir Ahmed paid ৳ 3,000.00 for "Bus tickets" in "Cox''s Bazar Trip". Your share: ৳ 900.00.',
    '/groups/1', NULL);

-- Make sure new rows get ids after the sample ids
ALTER TABLE users AUTO_INCREMENT = 100;
ALTER TABLE contacts AUTO_INCREMENT = 100;
ALTER TABLE transactions AUTO_INCREMENT = 100;
ALTER TABLE repayments AUTO_INCREMENT = 100;
ALTER TABLE notifications AUTO_INCREMENT = 100;
ALTER TABLE chat_messages AUTO_INCREMENT = 100;
ALTER TABLE expense_groups AUTO_INCREMENT = 100;
ALTER TABLE group_members AUTO_INCREMENT = 100;
ALTER TABLE group_expenses AUTO_INCREMENT = 100;
ALTER TABLE expense_shares AUTO_INCREMENT = 100;
ALTER TABLE group_settlements AUTO_INCREMENT = 100;
