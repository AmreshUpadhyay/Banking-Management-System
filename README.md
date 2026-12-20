# Banking Management System (Java Swing + PostgreSQL)

A desktop banking application that simulates everyday banking. Customers register, open accounts, deposit, withdraw, transfer money, view filtered transaction history and generate receipts. Administrators view all customers and accounts, activate or deactivate accounts, and monitor every transaction.

## 1. Technology stack

| Area | Technology |
|---|---|
| Language | Java 17 or newer (developed and compiled with JDK 21) |
| GUI | Java Swing |
| Database | PostgreSQL 13 or newer (tested with PostgreSQL 16) |
| Connectivity | JDBC with the PostgreSQL JDBC driver 42.x |
| IDE | IntelliJ IDEA, Eclipse or VS Code (any of them) |

## 2. Project structure

```
banking-management-system/
├── config/
│   └── db.properties                  Database URL, user and password
├── database/
│   └── banking_management_system.sql  Creates the database, tables and sample data
├── lib/
│   └── (place postgresql-42.x.jar here)
├── src/com/banking/
│   ├── Main.java                      Application entry point
│   ├── model/                         Entity classes (records and enums)
│   ├── dao/                           Database access (JDBC + PreparedStatement)
│   ├── service/                       Business rules and session handling
│   ├── ui/                            Java Swing screens
│   └── util/                          Connection, transactions, security, validation, formatting, receipts
├── tests/
│   └── IntegrationCheck.java          End-to-end test against the live database
├── receipts/                          Created automatically when receipts are generated
└── README.md
```

## 3. Setup instructions

1. **Install Java.** Install JDK 17 or newer, then check with `java -version` and `javac -version`.
2. **Install PostgreSQL.** Install PostgreSQL 13 or newer and remember the password you set for the `postgres` user. The installers include the `psql` command-line tool.
3. **Create the database.** From the project root run:
   `psql -h localhost -U postgres -d postgres -f database/banking_management_system.sql`
   You will be asked for the `postgres` password. The script uses `psql`'s `\connect` command, so run it from a terminal rather than pasting it into a GUI query window. On Windows, if `psql` is not on your PATH, run it from the PostgreSQL `bin` folder.
4. **Download the JDBC driver.** Get the PostgreSQL JDBC driver (version 42.x, for example `postgresql-42.7.4.jar`) from https://jdbc.postgresql.org/download/ and copy the jar into the `lib/` folder.
5. **Configure the connection.** Edit `config/db.properties` if your host, port, database name, user or password differ from the defaults.
6. **Compile.** From the project root:
   - Linux or macOS: `javac -d out -cp "lib/*" $(find src -name "*.java")`
   - Windows (Command Prompt): `dir /s /b src\*.java > sources.txt` and then `javac -d out -cp "lib\*" @sources.txt`
7. **Run.** From the project root (the program reads `config/` and writes `receipts/` relative to this folder):
   - Linux or macOS: `java -cp "out:lib/*" com.banking.Main`
   - Windows: `java -cp "out;lib\*" com.banking.Main`
8. **Using an IDE instead.** Mark `src` as the Sources Root, add the driver jar as a library, and run `com.banking.Main`. Make sure the working directory is the project root.

## 4. Sample login credentials

| Role | Username | Password | Details |
|---|---|---|---|
| Administrator | `admin` | `Admin@123` | Tick "Login as administrator" on the login screen |
| Customer | `john_doe` | `John@1234` | Customer ID CUS00000001. Savings 100000000001 (balance 23,000.00) and Current 100000000002 (balance 5,000.00) |
| Customer | `jane_smith` | `Jane@1234` | Customer ID CUS00000002. Savings 100000000003 (balance 14,000.00) |

The sample data includes a transfer of 2,000.00 from John's savings account to Jane's, so the history screens have content to show straight away.

## 5. How the project is built (module by module)

**Module 1: database connection and authentication.** `DBConnection` reads the settings and opens connections. `PasswordUtil` hashes passwords with PBKDF2. `AuthService` handles registration (with password policy checks and unique Customer ID generation), customer and admin login, and logout. `LoginFrame` and `RegisterFrame` are the first screens.

**Module 2: account management.** `AccountService` opens accounts with unique account numbers, lists them, and updates customer details. `AccountDetailsPanel` shows the accounts, the customer profile and the "open account" dialog. `AccountSelector` is the reusable account drop-down used on the other tabs.

**Module 3: banking operations.** `TransactionService` performs deposits, withdrawals and transfers. Each one runs inside a database transaction with row locks, so balances cannot go negative and a failed transfer leaves both accounts unchanged. `OperationsPanel` and `TransferPanel` are the forms for these actions.

**Module 4: transaction history and receipts.** `TransactionService.getHistory` and `TransactionDAO.search` filter by account, date range and type. `HistoryPanel` shows the results in a table, and `ReceiptGenerator` builds and saves the receipt text.

**Module 5: admin functions.** `AdminService` lists customers and accounts, activates or deactivates accounts, and monitors all transactions. `AdminDashboard` provides the three admin tabs.

## 6. Class and method reference

### util

| Class | Method | Purpose |
|---|---|---|
| `BankingException` | constructor | Checked exception for business errors (wrong password, insufficient balance, invalid input). Its message is shown to the user. |
| `DataAccessException` | constructor | Unchecked wrapper for SQL errors. Prints the root cause to the console. |
| `DBConnection` | static block | Reads `config/db.properties` (with defaults) and loads the PostgreSQL JDBC driver. |
| | `getConnection()` | Opens a new connection. Always used in try-with-resources. |
| | `testConnection()` | Returns true if the database can be reached. Called at startup. |
| `DBTransaction` | `execute(Work)` | Runs several statements as one unit. Commits on success and rolls back on any error. |
| `PasswordUtil` | `hash(password)` | Returns a PBKDF2-HMAC-SHA256 hash with a random salt, stored as `iterations:salt:hash`. |
| | `verify(password, stored)` | Compares a typed password with a stored hash in constant time. |
| `ValidationUtil` | `validatePassword(pw)` | Requires 8 to 64 characters with upper case, lower case, a digit and a special character. |
| | `validateFullName`, `validateUsername`, `validateEmail`, `validatePhone`, `validateAddress`, `validateAccountNumber` | Field-level checks with friendly messages. |
| | `checkAmount(amount)` | Amount must be above zero, have at most 2 decimals and not exceed the per-transaction limit. |
| | `parseAmount(text)` | Converts typed text to a validated BigDecimal with 2 decimals. |
| | `parseOptionalDate(text, name)` | Parses a yyyy-mm-dd date, or returns null for blank input. |
| `IdGenerator` | `customerId()` | Returns IDs such as CUS04817233. |
| | `accountNumber()` | Returns a random 12-digit account number that starts with 1. |
| | `transactionRef()` | Returns a reference such as TXN20261219103045482913, shown as the transaction ID. |
| `FormatUtil` | `money(amount)` | Formats an amount as currency with grouping and 2 decimals. |
| | `date`, `time`, `dateTime` | Format timestamps as dd-MM-yyyy and HH:mm:ss. |
| `ReceiptGenerator` | `buildReceipt(transaction, customerName)` | Builds the receipt text. |
| | `saveReceipt(text, ref)` | Writes `receipts/receipt_<ref>.txt` and returns the path. |

### model

| Class | Description |
|---|---|
| `User` | Record for a customer (users table). `passwordHash` holds the hash, never the plain password. |
| `Account` | Record for a bank account. Its `toString()` gives the label shown in drop-downs. |
| `Transaction` | Record for one money movement. `newEntry(...)` builds a new transaction to insert. |
| `Admin` | Record for an administrator. |
| `Status` | Enum: `ACTIVE`, `INACTIVE`. |
| `AccountType` | Enum: `SAVINGS`, `CURRENT`. |
| `TransactionType` | Enum: `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, `TRANSFER_OUT`. |

### dao

| Class | Method | Purpose |
|---|---|---|
| `UserDAO` | `insert(user)` | Saves a new customer. |
| | `findByUsername`, `findByEmail`, `findByCustomerId`, `findById` | Look up one customer and return an Optional. |
| | `findAll()` | All customers, sorted by name. |
| | `updateProfile(...)` | Updates name, email, phone and address. |
| `AccountDAO` | `insert(conn, account)` | Inserts an account inside a transaction (`INSERT ... RETURNING account_id`) and returns its ID. |
| | `findById`, `findByNumber`, `findByUserId`, `findAll` | Read accounts. |
| | `findByIdForUpdate(conn, id)` | Reads with a row lock (`FOR UPDATE`) for money movements. |
| | `updateBalance(conn, id, balance)`, `updateStatus(id, status)` | Change balances or status. |
| `TransactionDAO` | `insert(conn, transaction)` | Records a transaction inside a transaction. |
| | `search(accountId, from, to, type)` | Builds a PreparedStatement for history with any filters that are set. A null filter is ignored. |
| `AdminDAO` | `findByUsername(name)` | Loads an administrator for login. |

### service

| Class | Method | Purpose |
|---|---|---|
| `SessionManager` | `getCurrentUser`, `setCurrentUser`, `getCurrentAdmin`, `setCurrentAdmin`, `clear` | Keeps track of who is logged in. `clear` ends the session on logout. |
| `AuthService` | `register(...)` | Validates input, checks for duplicate username or email, generates a unique Customer ID, hashes the password and saves the customer. Returns the Customer ID. Usernames and emails are stored and compared in lowercase. |
| | `loginCustomer(user, pw)`, `loginAdmin(user, pw)` | Verify credentials and start a session. The error message does not say which part was wrong. |
| | `logout()` | Ends the session. |
| `AccountService` | `openAccount(userId, type, initialDeposit)` | Opens an account (limit of 5 per customer) and records the opening deposit in the same database transaction. |
| | `getAccounts(userId)` | Lists one customer's accounts. |
| | `updateCustomerInfo(...)` | Validates and saves profile changes, then refreshes the session. |
| | `checkOwnership(account, userId)`, `checkUsable(account, userId)` | Reject accounts owned by someone else (with the same message as "not found") and inactive accounts. |
| `TransactionService` | `deposit(userId, accountId, amount, note)` | Adds money inside a locked database transaction. |
| | `withdraw(userId, accountId, amount, note)` | Removes money only if the balance covers it. |
| | `transfer(userId, fromId, toNumber, amount, note)` | Locks both accounts in ID order, checks ownership, status and balance, updates both balances and writes TRANSFER_OUT and TRANSFER_IN rows. Returns the sender's row. |
| | `getHistory(userId, accountId, from, to, type)` | Returns one account's history after checking ownership and the date range. |
| `AdminService` | `getAllCustomers()`, `getAllAccounts()` | Admin lists. |
| | `setAccountStatus(accountId, status)` | Activates or deactivates an account. |
| | `monitorTransactions(from, to, type)` | Lists transactions from all accounts, with optional filters. |

### ui

| Class | Method | Purpose |
|---|---|---|
| `UIStyle` | `createButton`, `formPanel`, `addRow`, `card`, `buttonBar`, `styleTable` | Shared look and layout helpers. |
| | `showError`, `showInfo`, `showTransactionConfirmation` | Standard dialogs. The confirmation shows the transaction ID, type, amount and new balance. |
| `LoginFrame` | `handleLogin()` | Logs in as a customer or administrator and opens the matching dashboard. |
| `RegisterFrame` | `handleRegister()` | Creates the customer and shows the new Customer ID. |
| `CustomerDashboard` | `refreshAll()` | Updates the welcome text and reloads every tab. Runs when the user switches tabs. |
| | `logout()` | Ends the session and returns to the login screen. |
| `AccountDetailsPanel` | `refresh()` | Reloads the account table with current balances. |
| | `openNewAccount()`, `updateProfile()`, `showDetails()` | Open-account dialog, profile update, and account details (double-click a row). |
| `AccountSelector` | `reload()`, `getSelectedAccount()` | Drop-down of the customer's accounts that keeps the selection on reload. |
| `OperationsPanel` | `refresh()`, `deposit()`, `withdraw()` | Deposit and withdrawal forms with the balance of the selected account. |
| `TransferPanel` | `refresh()`, `transfer()` | Transfer form. Asks for confirmation before moving money. |
| `HistoryPanel` | `refresh()`, `loadHistory()` | Loads history with date and type filters. |
| | `generateReceipt()` | Saves the selected transaction as a receipt file and shows it. |
| `AdminDashboard` | `loadCustomers()`, `loadAccounts()`, `loadTransactions()` | Fill the three admin tables. |
| | `changeAccountStatus(status)` | Activates or deactivates the selected account. |
| `Main` | `main(args)` | Checks the database connection on the Swing thread, then opens the login screen. |

## 7. Security and validation

Passwords are never stored in plain text. They are hashed with PBKDF2-HMAC-SHA256, 65,536 iterations and a random 16-byte salt, and compared in constant time. Every SQL statement uses a PreparedStatement, so user input cannot change the query. The only text built into SQL strings is fixed column names written inside the DAO classes. Amounts are checked for being positive, having at most two decimals and staying under a per-transaction limit. The database also enforces these rules: `CHECK (balance >= 0)` stops negative balances, and `CHECK (amount > 0)` stops zero or negative transactions. Every money movement runs in one database transaction with `SELECT ... FOR UPDATE` row locks, so two operations on the same account cannot overdraw it, and a failed transfer rolls back completely. Customers can only see and operate on their own accounts. Account numbers that belong to someone else produce the same "not found" message as an account that does not exist.

## 8. Integration test

`tests/IntegrationCheck.java` runs 53 checks through the real services against the live PostgreSQL database. It covers login and logout, every banking operation, the history filters, registration, account limits, profile updates, admin actions, and a concurrency test in which ten simultaneous withdrawals must not overdraw an account.

The test creates customers and transactions, so reset the database before each run:

1. Reset: `psql -h localhost -U postgres -d postgres -f database/banking_management_system.sql`
2. Compile (after compiling the main code): `javac -d out -cp "lib/*" tests/IntegrationCheck.java`
3. Run from the project root: `java -cp "out:lib/*" IntegrationCheck` (on Windows, use `;` instead of `:`)

The last line should read `ALL 53 INTEGRATION CHECKS PASSED`.

## 9. Troubleshooting

| Symptom | Fix |
|---|---|
| "Could not connect to PostgreSQL" dialog at startup | Check that the PostgreSQL server is running and that the host, port, user and password in `config/db.properties` are correct. |
| "password authentication failed for user" | Correct `db.password` in `config/db.properties`. |
| "database \"banking_management_system\" does not exist" | Run the setup script (step 3). |
| "relation \"users\" does not exist" | The script was run against the wrong database. Run it with `-d postgres`. |
| "PostgreSQL JDBC driver not found" in the console | The driver jar is not in `lib/` or not on the classpath. Include `lib/*` in the `-cp` option. |
| "psql: command not found" | Add the PostgreSQL `bin` folder to your PATH, or run `psql` from that folder. |
| Warning "config/db.properties not found" | Run the program from the project root, not from inside `src` or `out`. |

## 10. Notes and limitations

This is a teaching project. Database calls run on the Swing event thread, which is fine at this size but would move to `SwingWorker` in a larger application. Currency is Indian Rupee (`FormatUtil.CURRENCY`) and can be changed in one place. The login screen does not lock accounts after repeated failed attempts. Adding that, email verification and encryption of stored personal data would be the next steps before production use.
