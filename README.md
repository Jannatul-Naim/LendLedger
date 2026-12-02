# LendLedger – Lend & Borrow Management System

University AOOP project. Users record money and items they lend or borrow, manage their contacts,
and search/filter all records. **Update 1** contains authentication, profile, contacts,
money records, item records and search/filter/sort.

| Folder | What it is |
|---|---|
| `lendledger-backend/` | Java 17 · Spring Boot 3 · JPA/Hibernate · Spring Security + JWT · MySQL 8 |
| `lendledger-frontend/` | React (Vite) · Bootstrap 5 · Axios · React Router |
| `database/` | `schema.sql` (MySQL tables) and `sample-data.sql` (demo users + records) |
| `postman/` | Postman collection with automatic tests for every endpoint |
| `lendledger-fastapi/` | *(Update 3 – Python settle-up & statistics service)* |

---

## 1. Requirements

| Tool | Version | Check with |
|---|---|---|
| JDK | 17 or newer | `java -version` |
| Maven | 3.9+ (or use IntelliJ's built-in Maven) | `mvn -v` |
| MySQL Server | 8.x | `mysql --version` |
| Node.js | 18+ (20 LTS recommended) | `node -v` |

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
| `karim@example.com` | `password123` | USER |
| `nusrat@example.com` | `password123` | USER |
| `admin@lendledger.com` | `admin123` | ADMIN (also auto-created at start-up if missing) |

### Run the unit tests
```bash
cd lendledger-backend
mvn test
```
48 tests: `TransactionStatusTest` (State pattern transitions), `MoneyTransactionTest`
(amount/repayment/status rules) and `TransactionServiceImplTest` (service + Mockito).
They do **not** need MySQL.

---

## 3. REST API (Update 1)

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
Reload `sample-data.sql` before running the collection a second time.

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

---

## 5. Where the OOP requirements are

| Requirement | Where |
|---|---|
| **Abstraction** | `entity/Transaction` – abstract class with abstract `getDisplayValue()`, `isSettled()`, `getType()` |
| **Inheritance** | `entity/BaseEntity` (id, createdAt, updatedAt) → all entities; `MoneyTransaction` / `ItemTransaction` extend `Transaction` (`@Inheritance(JOINED)`) |
| **Polymorphism** | `mapper/TransactionMapper` calls `getDisplayValue()`/`isSettled()` on any `Transaction`; one mixed list in the UI (`TransactionList.jsx`); `ApiException.getStatus()` in the exception handler |
| **Encapsulation** | No setters for status/amounts. Status changes only via `confirm()`, `cancel()`, `markOverdue()`, `addRepayment()`, `markReturned()`; profile via `updateProfile()`, `changePassword()` |
| **State pattern** | `enums/TransactionStatus` – each status overrides `allowedNext()`; `canMoveTo()`; `Transaction.changeStatus()` throws `InvalidStatusTransitionException` |
| **Factory pattern** | `factory/TransactionFactory` builds `MoneyTransaction` or `ItemTransaction` from a `TransactionRequest` and picks the starting status |
| **Interfaces** | Service interfaces (`AuthService`, `UserService`, `ContactService`, `TransactionService`, `FileStorageService`), `TransactionRequest` |
| **Observer / Strategy** | Planned for Update 2 (events → `Notifier`) and Update 3 (`SplitStrategy`) – see `event/package-info.java`, `scheduler/package-info.java` |
| **DTOs only** | `dto/**` records + `mapper/**`; entities are never returned |

### Business rules (Update 1)
* A user only sees/edits their own contacts and records (every query filters by owner id → 404 otherwise).
* If a contact's phone/email belongs to a registered user, the contact is **linked**; records with a
  linked contact start as `PENDING_CONFIRMATION` (confirmation itself arrives in Update 2), others start `ACTIVE`.
* Records can be edited or deleted only while `PENDING_CONFIRMATION` or `ACTIVE`.
* A contact with records cannot be deleted.
* Money is always `BigDecimal`; amounts only – no payment methods.
