# LendLedger – Lend & Borrow Management System

University AOOP project. Users record money and items they lend or borrow, manage their contacts,
and search/filter all records.

* **Update 1** – authentication, profile, contacts, money records, item records and search/filter/sort.
* **Update 2** – repayments + repayment history, item returns, confirm/reject by the other person
  ("Shared with me"), live notifications (WebSocket) + browser push notifications, automatic
  overdue detection and due-date reminders (Spring Scheduler), manual reminders and chat.
* **Update 3** – groups with shared expenses (equal / exact / percentage / shares split), payments
  inside a group, "who pays whom" settle-up and dashboard statistics (small Python FastAPI service),
  Chart.js dashboard, Excel reports (Apache POI), group notifications and an admin page.

| Folder | What it is |
|---|---|
| `lendledger-backend/` | Java 17 · Spring Boot 3 · JPA/Hibernate · Spring Security + JWT · MySQL 8 |
| `lendledger-frontend/` | React (Vite) · Bootstrap 5 · Axios · React Router · Chart.js · SockJS + STOMP |
| `lendledger-fastapi/` | Python 3 · FastAPI · pandas – **only** group settle-up and dashboard statistics |
| `database/` | `schema.sql` (MySQL tables), `sample-data.sql` (demo data), `migrate-update2.sql`, `migrate-update3.sql` |
| `postman/` | Postman collection with automatic tests for every endpoint |

How the parts talk to each other:

```
React (5173) ──REST + WebSocket──▶ Spring Boot (8080) ──JDBC──▶ MySQL
                                        │
                                        └──REST + X-Internal-Key──▶ FastAPI (8000)
```
The browser never calls FastAPI. Spring Boot owns the database and all security; it sends FastAPI
only the numbers it needs and gets the calculated result back.

---

## 1. Requirements

| Tool | Version | Check with |
|---|---|---|
| JDK | 17 or newer | `java -version` |
| Maven | 3.9+ (or use IntelliJ's built-in Maven) | `mvn -v` |
| MySQL Server | 8.x | `mysql --version` |
| Node.js | 18+ (20 LTS recommended) | `node -v` |
| Python | 3.10+ (3.12/3.13 tested) | `python --version` (Windows: `py --version`) |

## 2. Run it step by step

### Step 1 – MySQL
1. Start MySQL (XAMPP/WAMP/MySQL Workbench/service – any is fine).
2. Create the tables and load the demo data (from the project root):
   ```bash
   mysql -u root -p < database/schema.sql
   mysql -u root -p lendledger < database/sample-data.sql
   ```
   *Skipping this is OK too:* the backend creates the database (`createDatabaseIfNotExist=true`)
   and the tables (`ddl-auto=update`) itself – you just will not have demo data.

### Step 2 – Backend (port 8080)
1. Open `lendledger-backend/src/main/resources/application.properties` and set your MySQL
   user/password (default is `root` / `root`):
   ```properties
   spring.datasource.username=${DB_USERNAME:root}
   spring.datasource.password=${DB_PASSWORD:root}
   ```
   (or set the environment variables `DB_USERNAME` / `DB_PASSWORD` instead).
2. Start it:
   ```bash
   cd lendledger-backend
   mvn spring-boot:run
   ```
   In IntelliJ: open the `lendledger-backend` folder and run `LendLedgerApplication`.
3. You should see `Started LendLedgerApplication`. Uploaded photos are saved in
   `lendledger-backend/uploads/` and served at `http://localhost:8080/uploads/...`.
4. On the first start the backend creates **VAPID keys** for browser push and saves them in
   `lendledger-backend/vapid-keys.properties` (git-ignored – keep it, otherwise browsers have
   to subscribe again). Nothing to configure.

### Coming from Update 1 or 2? (existing database)
Pick one:
* re-run `schema.sql` + `sample-data.sql` (resets the demo data – easiest), **or**
* run the migration(s) once (keeps your data): from Update 1 run `migrate-update2.sql` and then
  `migrate-update3.sql`; from Update 2 run only `migrate-update3.sql`:
  ```bash
  mysql -u root -p lendledger < database/migrate-update3.sql
  ```
  **or**
* just start the backend – `ddl-auto=update` adds the new tables and columns itself.

### Step 2b – FastAPI statistics service (port 8000)
Needed for the dashboard charts and the group "who pays whom" suggestions. Everything else works
without it (the pages then show a short "service not running" message).
```bash
cd lendledger-fastapi
python -m venv .venv
```
Activate the virtual environment – macOS/Linux: `source .venv/bin/activate`,
Windows: `.venv\Scripts\activate`. Then:
```bash
pip install -r requirements.txt
uvicorn app.main:app --port 8000
```
Check **http://localhost:8000/health** → `{"status":"ok"}`; the interactive docs are at
**http://localhost:8000/docs**.

The backend sends a shared key in the `X-Internal-Key` header. Both sides default to the same demo
value, so nothing has to be set for a local run. To change it, set the **same** value in both places:
`LENDLEDGER_INTERNAL_KEY` (for FastAPI) and `FASTAPI_API_KEY` (for Spring Boot). If FastAPI runs
somewhere else, set `FASTAPI_URL` (default `http://localhost:8000`).

### Step 3 – Frontend (port 5173)
```bash
cd lendledger-frontend
npm install
npm run dev
```
Open **http://localhost:5173**. (If your backend is not on `localhost:8080`, copy `.env.example`
to `.env` and change `VITE_API_URL`.)

### Demo accounts (from `sample-data.sql`)

| Email | Password | Role |
|---|---|---|
| `rahim@example.com` | `password123` | USER – owns most demo records |
| `karim@example.com` | `password123` | USER – Rahim's linked contact: 2 records wait for his confirmation, 2 notifications, chat |
| `nusrat@example.com` | `password123` | USER |
| `tanvir@example.com` | `password123` | USER – Karim's linked contact, member of the trip group |
| `admin@lendledger.com` | `admin123` | ADMIN (also auto-created at start-up if missing) |

**Try Update 2 with two browsers:** log in as Rahim in one browser and as Karim in another
(or a private window). Open record *৳ 2,000.00* as Karim (*Shared with me*) and confirm it –
Rahim gets a live toast and his page refreshes. Then record a repayment as Rahim, send a reminder,
or chat with each other.

**Browser notifications:** *Profile → Browser notifications → on*. Works on `http://localhost`
in Chrome, Edge and Firefox (push needs `localhost` or HTTPS). When LendLedger is open and in front
you get an in-page toast; otherwise a system notification.

**Try Update 3:**
* Log in as Rahim – the **Home** page now shows the dashboard: totals, a monthly *lent vs borrowed*
  chart, records by status, the biggest open balances and what is due in the next 7 days
  (every chart has a *Table* button that shows the same numbers as a table).
* **Groups → Cox's Bazar Trip** (Rahim, Karim, Tanvir): three expenses split *equally*, by *exact
  amounts* and by *percentage*, one payment, the balance of every member and the suggested payments
  ("Karim pays Rahim ৳ 2,100.00", "Tanvir pays Rahim ৳ 700.00"). Open the same group as Karim in a
  second browser, add an expense, and Rahim's page updates live with a toast.
* *Mark paid* on a suggestion records the payment; when every balance is zero, members can leave
  and the owner can delete the group.
* **Excel** buttons: on *Records* (uses the current filters) and on a group page.
* Log in as `admin@lendledger.com` – the **Admin** menu shows counts and all users.

### Run the unit tests
```bash
cd lendledger-backend
mvn test
```
119 tests, no MySQL and no Python needed:
`TransactionStatusTest` (State pattern), `MoneyTransactionTest` + `ItemTransactionTest` (entity rules,
repayment history, returns), `TransactionServiceImplTest`, `TransactionActionServiceImplTest`
(who may confirm/repay/remind), `NotificationServiceImplTest` (Strategy – every channel is used, a broken
one does not stop the others), `DueDateServiceImplTest` (overdue + reminders with a fixed date) and for
Update 3: `SplitStrategyTest` (all four splits + rounding), `GroupEntitiesTest`,
`GroupBalanceCalculatorTest`, `GroupServiceImplTest`, `GroupExpenseServiceImplTest` (who may do what),
`ReportServiceImplTest` (opens the generated Excel file again and checks it), `StatsServiceImplTest`,
`FastApiClientTest` (against a tiny fake HTTP server – also "service down") and
`GroupNotificationListenerTest`.

The Python service has its own tests (11, pytest – installed by `requirements.txt`, run inside the activated `.venv`):
```bash
cd lendledger-fastapi
pytest
```

---

## 3. REST API

All endpoints except `/api/auth/**` need the header `Authorization: Bearer <token>`.

| Method | URL | Body | Notes |
|---|---|---|---|
| POST | `/api/auth/register` | JSON `{fullName, email, phone?, password}` | 201 + token |
| POST | `/api/auth/login` | JSON `{email, password}` | token |
| GET | `/api/users/me` | – | my profile |
| PUT | `/api/users/me` | JSON `{fullName, phone?}` | |
| PUT | `/api/users/me/password` | JSON `{currentPassword, newPassword, confirmNewPassword}` | |
| POST | `/api/users/me/photo` | multipart: `photo` (file) | JPG/PNG/GIF/WEBP, max 5 MB |
| GET | `/api/contacts?search=` | – | search name/phone/email |
| POST | `/api/contacts` | JSON `{name, phone?, email?, note?}` | auto-links to a registered user |
| GET / PUT / DELETE | `/api/contacts/{id}` | JSON for PUT | delete blocked if the contact has records |
| POST | `/api/transactions/money` | JSON `{contactId, direction, amount, transactionDate, dueDate?, note?}` | |
| POST | `/api/transactions/item` | multipart: `contactId, direction, itemName, description?, conditionGiven, transactionDate, expectedReturnDate?, note?, photo?` | |
| GET | `/api/transactions` | query: `type, direction, status, contactId, from, to, q, page, size, sort` | paged |
| GET / PUT / DELETE | `/api/transactions/{id}` | JSON for PUT | edit/delete only while `PENDING_CONFIRMATION` or `ACTIVE` |

**Update 2 endpoints**

| Method | URL | Body | Who |
|---|---|---|---|
| GET | `/api/transactions/shared` | same query as `/api/transactions` (no `contactId`); `direction` is from *my* side | the other person |
| GET | `/api/transactions/{id}` | – | owner **or** the other person (`viewerRole` says which) |
| POST | `/api/transactions/{id}/repayments` | JSON `{amount, paidDate, note?}` | owner, open money record |
| GET | `/api/transactions/{id}/repayments` | – | owner + other person |
| POST | `/api/transactions/{id}/return` | JSON `{conditionReturned, returnedDate}` | owner, open item record |
| POST | `/api/transactions/{id}/cancel` | – | owner (`PENDING_CONFIRMATION`/`ACTIVE` only) |
| POST | `/api/transactions/{id}/remind` | – | owner, linked contact, once per day |
| POST | `/api/transactions/{id}/confirm` · `/reject` | – | the other person, `PENDING_CONFIRMATION` only |
| GET | `/api/notifications?page=&size=` · `/unread-count` | – | |
| PUT | `/api/notifications/{id}/read` · `/read-all` | – | |
| GET | `/api/chats` · `/api/chats/unread-count` | – | conversation list / counter |
| GET / POST | `/api/chats/{userId}/messages` | JSON `{content}` for POST | linked contacts only (else 403) |
| PUT | `/api/chats/{userId}/read` | – | |
| GET | `/api/push/public-key` | – | VAPID public key |
| POST | `/api/push/subscribe` · `/unsubscribe` | browser `PushSubscription.toJSON()` · `{endpoint}` | |

**Update 3 endpoints** (a user who is not a member of the group gets 404)

| Method | URL | Body | Who |
|---|---|---|---|
| GET / POST | `/api/groups` | JSON `{name, description?, memberIds[]}` for POST | my groups / create (members must be my linked contacts) |
| GET / PUT / DELETE | `/api/groups/{id}` | JSON `{name, description?}` for PUT | members / owner / owner (only when all balances are 0) |
| GET | `/api/groups/{id}/candidates` | – | linked contacts that can still be added |
| POST | `/api/groups/{id}/members` | JSON `{userId}` | owner |
| DELETE | `/api/groups/{id}/members/{userId}` | – | owner removes, or a member leaves (balance must be 0) |
| GET / POST | `/api/groups/{id}/expenses` | JSON `{description, amount, paidByUserId, expenseDate, splitType, shares:[{userId, value?}], note?}` | members |
| DELETE | `/api/groups/{id}/expenses/{expenseId}` | – | who added it, or the owner |
| GET / POST | `/api/groups/{id}/settlements` | JSON `{fromUserId, toUserId, amount, settledDate, note?}` | members; only the payer or receiver may record it |
| DELETE | `/api/groups/{id}/settlements/{settlementId}` | – | who added it, or the owner |
| GET | `/api/groups/{id}/settle-up` | – | balances + suggested payments (FastAPI) |
| GET | `/api/stats/dashboard?months=6` | – | dashboard numbers (FastAPI), `months` 1–24 |
| GET | `/api/reports/transactions.xlsx` | same query as `/api/transactions` + `includeShared=true/false` | Excel: *Records*, *Repayments*, *Summary* |
| GET | `/api/reports/groups/{id}.xlsx` | – | Excel: *Expenses*, *Balances*, *Payments*, *Suggested payments*, *Summary* |
| GET | `/api/admin/overview` | – | ADMIN only (403 otherwise) |
| GET | `/api/admin/users?q=&page=&size=` | – | ADMIN only |

`splitType` and the `value` in each share:

| `splitType` | `value` | Example (৳ 1,000, 3 people) |
|---|---|---|
| `EQUAL` | not needed | 333.34 / 333.33 / 333.33 (the extra paisa goes to the first person) |
| `EXACT` | the amount in taka – must add up to the total | 500 / 300 / 200 |
| `PERCENTAGE` | percent – must add up to 100 | 50 / 30 / 20 → 500 / 300 / 200 |
| `SHARES` | a weight (whole or decimal) | 2 / 1 / 1 → 500 / 250 / 250 |

**FastAPI service** (called only by the backend, header `X-Internal-Key`): `GET /health`,
`POST /settle-up` (members, expenses, payments → balances + a short list of payments that settles
everyone), `POST /stats/dashboard` (the user's records → totals, monthly sums, counts, top people,
due soon). If it is not running, those two backend endpoints answer **503** with
*"The statistics service is not running. Start lendledger-fastapi and try again."*; the group Excel
file is still created, with "Not available" on the *Suggested payments* sheet.

**WebSocket:** SockJS endpoint `http://localhost:8080/ws`, STOMP. Send the JWT in the CONNECT frame
header `Authorization: Bearer <token>`. Subscribe to `/user/queue/notifications` and `/user/queue/chat`
(other destinations are refused).

**Scheduler** (times in `application.properties`): every night at 00:05 past-due records become
`OVERDUE` (both people are notified); every morning at 09:00 both people get a "due soon" reminder one
day before the due date. Both jobs also run once at start-up.

Allowed `sort` fields: `transactionDate, dueDate, createdAt, updatedAt, status, direction, contact.name`
(e.g. `sort=dueDate,asc`). Every error comes back as JSON:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/contacts", "fieldErrors": { "name": "Name is required" } }
```

## 4. Postman

Import `postman/LendLedger.postman_collection.json`, load `sample-data.sql`, then run the
folders **in order** (Collection Runner works too). *Login* stores the JWT automatically and the
create requests store the new ids. For the two file requests, pick an image in the *Body* tab.
Reload `sample-data.sql` before running the collection a second time. For folders 9–12 the
FastAPI service must be running (Step 2b).

| # | Request | Expected |
|---|---|---|
| 1 | Register new user | 201, token, role USER |
| 2 | Register duplicate email | 409 |
| 3 | Register invalid data | 400 with `fieldErrors` |
| 4 | Login wrong password | 401 |
| 5 | Login (rahim) | 200, token saved |
| 6 | Get my profile | 200, no password field |
| 7 | Update profile / phone used by someone else | 200 / 409 |
| 8 | Change password wrong current / mismatch | 400 / 400 |
| 9 | Upload profile photo | 200, `/uploads/profiles/...` |
| 10 | Any request without token | 401 |
| 11 | Create contact / duplicate phone | 201 / 409 |
| 12 | Create contact with `nusrat@example.com` | 201, `linked: true` |
| 13 | List, search `?search=sad`, get, update contact | 200 |
| 14 | Get another user's contact (`/api/contacts/4`) | 404 |
| 15 | Delete contact that has records (`/api/contacts/2`) | 400 |
| 16 | Create money record | 201, ACTIVE, `৳ 1,500.00` |
| 17 | Create money record for linked contact (id 1) | 201, PENDING_CONFIRMATION |
| 18 | Create money invalid / wrong enum | 400 / 400 |
| 19 | Create item record (multipart, optional photo) | 201, `Scientific Calculator (GOOD)` |
| 20 | List / filters / overdue / text search / paging + sorting | 200 |
| 21 | Sort by unknown field, `from` after `to` | 400 |
| 22 | Update money (amount) / update item (name, condition) | 200 |
| 23 | Update SETTLED record (`/5`) / delete PARTIALLY_PAID (`/2`) | 400 / 400 |
| 24 | Get another user's record (`/9`) | 404 |
| 25 | Delete item, delete money, get deleted | 204, 204, 404 |
| 26 | Delete the (now empty) contact | 204 |
| **Update 2** | | |
| 27 | Login as Karim (saves `karimToken`) | 200 |
| 28 | Karim: shared records / view record 3 | 200, `viewerRole: COUNTERPARTY` |
| 29 | Rahim confirms his own record / Karim confirms record 3 / again | 403 / 200 ACTIVE / 400 |
| 30 | Karim rejects record 8 | 200 CANCELLED |
| 31 | Rahim repayment 500 / Karim repayment / too much / invalid | 201 PARTIALLY_PAID / 403 / 400 / 400 |
| 32 | Repayment history (as Karim) | 200, 1 entry |
| 33 | Reminder / second reminder today / reminder to unlinked contact | 200 / 400 / 400 |
| 34 | Cancel PARTIALLY_PAID / cancel ACTIVE record 1 | 409 / 200 |
| 35 | Mark item 6 returned / "return" a money record | 200 SETTLED / 400 |
| 36 | Notifications list, unread count, mark one read, Karim marks Rahim's | 200 … / 404 |
| 37 | Chat: conversations, send, unread count, messages, mark read | 200 / 201 |
| 38 | Chat with yourself / with a non-linked user / empty message | 400 / 403 / 400 |
| 39 | Push public key / subscribe with `http://` / without keys | 200 / 400 / 400 |
| **Update 3** | | |
| 40 | Login as Tanvir / as Admin (save `tanvirToken`, `adminToken`) | 200 |
| 41 | My groups / group 1 detail as Karim (balances +2800 / −2100 / −700) | 200 |
| 42 | Admin opens group 1 (not a member) / Karim adds a member (not owner) | 404 / 403 |
| 43 | Add a user who is not a linked contact / create with a blank name | 400 / 400 |
| 44 | Create a group with Karim and Tanvir (saves `groupId`), candidates, rename / rename as Karim | 201, 200, 200 / 403 |
| 45 | Expense SHARES 2:1:1 / EQUAL 100 between 3 | 201 (500/250/250) / 201 (33.34/33.33/33.33) |
| 46 | Percentage ≠ 100, exact amounts ≠ total, payer not a member, future date | 400 each |
| 47 | Tanvir deletes Karim's expense / lists expenses | 403 / 200 |
| 48 | Settle-up of the trip (FastAPI) | 200, Karim→Rahim 2100, Tanvir→Rahim 700 |
| 49 | Rahim records a payment between two others / Tanvir pays Karim 250 / pays himself | 403 / 201 / 400 |
| 50 | Tanvir leaves while he owes / Karim removes Tanvir / Rahim deletes a group with open balances | 400 / 403 / 400 |
| 51 | Settlements list, delete own payment, settle-up of the new group | 200 / 204 / 200 |
| 52 | Dashboard (FastAPI) / `months=30` | 200 / 400 |
| 53 | Records Excel (all, money I lent) / bad date range | 200 `.xlsx` / 400 |
| 54 | Group Excel as Karim / as Admin (not a member) | 200 `.xlsx` / 404 |
| 55 | Admin overview as Rahim / as Admin, users search `tanvir` | 403 / 200, 200 |

---

## 5. Where the OOP requirements are

| Requirement | Where |
|---|---|
| **Abstraction** | `entity/Transaction` – abstract class with abstract `getDisplayValue()`, `isSettled()`, `getType()` |
| **Inheritance** | `entity/BaseEntity` (id, createdAt, updatedAt) → all entities; `MoneyTransaction` / `ItemTransaction` extend `Transaction` (`@Inheritance(JOINED)`) |
| **Polymorphism** | `mapper/TransactionMapper` calls `getDisplayValue()`/`isSettled()` on any `Transaction`; one mixed list in the UI (`TransactionList.jsx`); `ApiException.getStatus()` in the exception handler; the Excel report and the dashboard treat money and item records through the same `Transaction` type; `GroupExpenseServiceImpl` calls `split()` on whichever `SplitStrategy` it gets |
| **Encapsulation** | No setters for status/amounts. Status changes only via `confirm()`, `cancel()`, `markOverdue()`, `addRepayment()`, `markReturned()`; profile via `updateProfile()`, `changePassword()` |
| **State pattern** | `enums/TransactionStatus` – each status overrides `allowedNext()`; `canMoveTo()`; `Transaction.changeStatus()` throws `InvalidStatusTransitionException` |
| **Factory pattern** | `factory/TransactionFactory` builds `MoneyTransaction` or `ItemTransaction` from a `TransactionRequest` and picks the starting status |
| **Interfaces** | Service interfaces (`AuthService`, `UserService`, `ContactService`, `TransactionService`, `TransactionActionService`, `NotificationService`, `ChatService`, `DueDateService`, `PushSubscriptionService`, `FileStorageService`, `GroupService`, `GroupExpenseService`, `SettleUpService`, `StatsService`, `ReportService`, `AdminService`), `TransactionRequest`, `Notifier`, `SplitStrategy` |
| **Observer pattern** | Services only *publish* events (`event/TransactionCreatedEvent`, `TransactionConfirmedEvent`, `RepaymentAddedEvent`, `DueReminderEvent`, `ChatMessageSentEvent`, `GroupMemberAddedEvent`, `GroupExpenseAddedEvent`, `GroupSettlementAddedEvent`, …). `TransactionNotificationListener`, `ChatEventListener` and `GroupNotificationListener` *observe* them (`@TransactionalEventListener` – runs only after a successful commit) and decide who is notified |
| **Strategy pattern** | 1) `service/notifier/Notifier` with `WebSocketNotifier` and `WebPushNotifier`; `NotificationServiceImpl` gets a `List<Notifier>` and calls each one – a new channel = one new class. 2) `service/split/SplitStrategy` with `EqualSplitStrategy`, `ExactSplitStrategy`, `PercentageSplitStrategy`, `SharesSplitStrategy`; `SplitStrategyResolver` picks one by `SplitType` – a new way to split = one new class |
| **Template Method** | `service/split/AbstractSplitStrategy.split()` fixes the steps (check input → raw amounts → round to paisa so the total is exact); each strategy only fills in its own step |
| **Generics / Builder** | `service/report/ExcelSheet<T>` – `.text("Name", row -> …)`, `.money(…)`, `.date(…)` … `.write(workbook, styles, "Sheet", rows)` builds one Excel sheet for any row type; used by every report sheet |
| **Composition** | `ExpenseGroup` owns its `GroupMember`s, `GroupExpense` owns its `ExpenseShare`s (`cascade` + `orphanRemoval`); members are added/removed only through `addMember()` / `removeMember()` |
| **DTOs only** | `dto/**` records + `mapper/**`; entities are never returned |

### Business rules
* A user only sees/edits their own contacts and records (every query filters by owner id → 404 otherwise).
* If a contact's phone/email belongs to a registered user, the contact is **linked**; records with a
  linked contact start as `PENDING_CONFIRMATION`, others start `ACTIVE`.
* The linked user (the *other person*) sees these records under **Shared with me**, from their own side
  ("Rahim lent" = "I borrowed"), and can **confirm** (→ `ACTIVE`) or **reject** (→ `CANCELLED`) them.
  Only the owner changes a record; actions of the wrong side get 403.
* Repayments: amount > 0, not more than what is left, date not before the record date and not in the
  future; the last one settles the record. Every repayment is kept as history (`repayments` table).
* Returning an item stores the condition and date and settles the record.
* Reminders: only to a linked contact, only for open records, at most one per day per record.
* Chat only between users connected by a linked contact (either address book).
* Records can be edited or deleted only while `PENDING_CONFIRMATION` or `ACTIVE`.
* A contact with records cannot be deleted.
* Money is always `BigDecimal`; amounts only – no payment methods.

**Groups (Update 3)**
* Only members can see a group (others get 404). Only the owner can rename it, add or remove members
  and delete it (others get 403).
* You can only add people who are your **linked contacts**.
* An expense is paid by one member and split between members; the shares always add up exactly to the
  amount (rounded to paisa). Its date cannot be in the future.
* Balance of a member = paid − own shares + payments made − payments received. Positive = gets money
  back, negative = owes. The sum of all balances is always 0.
* A payment (*settlement*) can only be recorded by the person who paid or the person who received it,
  and nobody can pay themselves.
* Expenses and payments can be deleted by who added them or by the owner.
* A member can leave (and the owner can remove someone) only when that person's balance is 0. The owner
  cannot leave. A group can be deleted only when every balance is 0.
* Settle-up suggests **few payments** (never more than *people with a balance − 1*): the person who
  owes the most pays the person who gets back the most, and so on.
* Group members get live + push notifications when they are added, when an expense with their share is
  added, and when a payment to/from them is recorded.
