/*
 * Integration test: runs the real services against the live PostgreSQL database.
 * It creates customers, accounts and transactions, so reset the database first:
 *   psql -h localhost -U postgres -d postgres -f database/banking_management_system.sql
 * Compile and run from the project root:
 *   javac -d out -cp "lib/*" tests/IntegrationCheck.java
 *   java -cp "out:lib/*" IntegrationCheck          (Windows: use ';' instead of ':')
 * Expected last line: ALL 53 INTEGRATION CHECKS PASSED
 */
import com.banking.model.*;
import com.banking.service.*;
import com.banking.util.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class IntegrationCheck {
    static int passes = 0, fails = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS " : "FAIL ") + name);
        if (ok) passes++; else fails++;
    }

    interface Step { Object run() throws Exception; }

    /** The step must be refused with a BankingException (a business rule). */
    static void refused(String name, Step step) {
        try {
            step.run();
            check(name + " (was NOT refused)", false);
        } catch (BankingException e) {
            check(name + " -> \"" + e.getMessage() + "\"", true);
        } catch (Exception e) {
            check(name + " (unexpected " + e + ")", false);
        }
    }

    public static void main(String[] args) throws Exception {
        AuthService auth = new AuthService();
        AccountService accounts = new AccountService();
        TransactionService tx = new TransactionService();
        AdminService admin = new AdminService();

        System.out.println("== Module 1: authentication");
        refused("wrong password", () -> auth.loginCustomer("john_doe", "Wrong@123"));
        refused("unknown user", () -> auth.loginCustomer("nobody_here", "Whatever@1"));
        User john = auth.loginCustomer("john_doe", "John@1234");
        check("john logs in with CUS00000001", john.customerId().equals("CUS00000001"));
        User johnUpper = auth.loginCustomer("JOHN_DOE", "John@1234");
        check("username login is case-insensitive", johnUpper.userId() == john.userId());
        refused("admin login with a customer password", () -> auth.loginAdmin("admin", "John@1234"));
        Admin adm = auth.loginAdmin("admin", "Admin@123");
        check("admin logs in", adm.fullName().equals("System Administrator"));
        auth.logout();
        check("logout clears the session", SessionManager.getCurrentUser() == null && SessionManager.getCurrentAdmin() == null);

        System.out.println("== Module 2: accounts");
        List<Account> johnAccounts = accounts.getAccounts(john.userId());
        check("john has his 2 seeded accounts", johnAccounts.size() == 2);
        Account sav = johnAccounts.get(0);
        check("john's savings is 100000000001 with 23000.00",
                sav.accountNumber().equals("100000000001") && sav.balance().compareTo(new BigDecimal("23000.00")) == 0);
        User jane = auth.loginCustomer("jane_smith", "Jane@1234");
        Account janeSav = accounts.getAccounts(jane.userId()).get(0);

        System.out.println("== Module 3: banking operations");
        Transaction dep = tx.deposit(john.userId(), sav.accountId(), new BigDecimal("500"), "Test deposit");
        check("deposit 500 -> balance 23500.00", dep.balanceAfter().compareTo(new BigDecimal("23500.00")) == 0);
        check("deposit returns a TXN reference", dep.transactionRef().startsWith("TXN"));
        refused("withdraw more than the balance", () -> tx.withdraw(john.userId(), sav.accountId(), new BigDecimal("999999"), null));
        Transaction wd = tx.withdraw(john.userId(), sav.accountId(), new BigDecimal("100"), null);
        check("withdraw 100 -> balance 23400.00", wd.balanceAfter().compareTo(new BigDecimal("23400.00")) == 0);
        refused("negative deposit", () -> tx.deposit(john.userId(), sav.accountId(), new BigDecimal("-5"), null));
        refused("zero withdrawal", () -> tx.withdraw(john.userId(), sav.accountId(), BigDecimal.ZERO, null));
        Transaction out = tx.transfer(john.userId(), sav.accountId(), "100000000003", new BigDecimal("1000"), "Test transfer");
        check("transfer 1000: sender balance 22400.00", out.balanceAfter().compareTo(new BigDecimal("22400.00")) == 0);
        check("sender row is TRANSFER_OUT with a counterparty", out.type() == TransactionType.TRANSFER_OUT && out.relatedAccountId() != null);
        Account janeAfter = accounts.getAccounts(jane.userId()).get(0);
        check("transfer credited jane: 14000 + 1000 = 15000.00", janeAfter.balance().compareTo(new BigDecimal("15000.00")) == 0);
        refused("transfer to the same account", () -> tx.transfer(john.userId(), sav.accountId(), "100000000001", new BigDecimal("10"), null));
        refused("transfer out of another customer's account", () -> tx.transfer(john.userId(), janeSav.accountId(), "100000000002", new BigDecimal("10"), null));
        refused("transfer to an unknown account", () -> tx.transfer(john.userId(), sav.accountId(), "999999999999", new BigDecimal("10"), null));
        refused("transfer over the balance", () -> tx.transfer(john.userId(), sav.accountId(), "100000000003", new BigDecimal("1000000"), null));
        refused("malformed destination account number", () -> tx.transfer(john.userId(), sav.accountId(), "12345", new BigDecimal("10"), null));

        System.out.println("== Module 4: transaction history");
        List<Transaction> all = tx.getHistory(john.userId(), sav.accountId(), null, null, null);
        check("history: 2 seeded rows + 3 new rows = 5", all.size() == 5);
        check("history is newest first",
                all.get(0).transactionDate().compareTo(all.get(all.size() - 1).transactionDate()) >= 0);
        List<Transaction> outs = tx.getHistory(john.userId(), sav.accountId(), null, null, TransactionType.TRANSFER_OUT);
        check("type filter TRANSFER_OUT returns 2 rows", outs.size() == 2);
        check("history shows the counterparty account number", outs.get(0).counterpartyNumber() != null);
        List<Transaction> jan = tx.getHistory(john.userId(), sav.accountId(),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null);
        check("date filter for January returns the 2 seeded rows", jan.size() == 2);
        refused("history with From after To", () -> tx.getHistory(john.userId(), sav.accountId(),
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null));
        refused("history of another customer's account", () -> tx.getHistory(john.userId(), janeSav.accountId(), null, null, null));

        System.out.println("== Module 2 (continued): registration and new accounts");
        String newId = auth.register("Test Person", "test_person", "Test@1234", "Test@1234",
                "Test.Person@Example.com", "5551234567", "1 Test Road");
        check("registration returns a Customer ID", newId.matches("CUS\\d{8}"));
        refused("duplicate username in another case", () -> auth.register("X Y", "TEST_PERSON", "Test@1234", "Test@1234",
                "other@example.com", "5551234568", ""));
        refused("duplicate email in another case", () -> auth.register("X Y", "other_user", "Test@1234", "Test@1234",
                "test.person@example.com", "5551234569", ""));
        refused("password confirmation mismatch", () -> auth.register("X Y", "other_two", "Test@1234", "Test@9999",
                "two@example.com", "5551234570", ""));
        refused("weak password", () -> auth.register("X Y", "other_three", "weak", "weak",
                "three@example.com", "5551234571", ""));
        User tp = auth.loginCustomer("test_person", "Test@1234");
        check("new customer can log in", tp.customerId().equals(newId));
        Account cur = accounts.openAccount(tp.userId(), AccountType.CURRENT, new BigDecimal("250"));
        check("opened account starts with 250.00", cur.balance().compareTo(new BigDecimal("250.00")) == 0);
        check("opening deposit is recorded in history",
                tx.getHistory(tp.userId(), cur.accountId(), null, null, null).size() == 1);
        Account empty = accounts.openAccount(tp.userId(), AccountType.SAVINGS, null);
        check("account opened without a deposit has 0.00", empty.balance().signum() == 0);
        refused("sixth account is refused", () -> {
            for (int i = 0; i < 4; i++) accounts.openAccount(tp.userId(), AccountType.SAVINGS, null);
            return null;
        });
        User updated = accounts.updateCustomerInfo(tp.userId(), "Test Person Updated",
                "test.person@example.com", "5551234567", "2 New Road");
        check("profile update saved", updated.fullName().equals("Test Person Updated") && updated.address().equals("2 New Road"));
        check("session refreshed after profile update", SessionManager.getCurrentUser().fullName().equals("Test Person Updated"));
        refused("profile email already used by another customer", () -> accounts.updateCustomerInfo(tp.userId(),
                "Test Person", "jane.smith@example.com", "5551234567", ""));

        System.out.println("== Module 5: admin");
        admin.setAccountStatus(sav.accountId(), Status.INACTIVE);
        refused("deposit to a deactivated account", () -> tx.deposit(john.userId(), sav.accountId(), new BigDecimal("10"), null));
        admin.setAccountStatus(sav.accountId(), Status.ACTIVE);
        check("reactivated account accepts a deposit",
                tx.deposit(john.userId(), sav.accountId(), new BigDecimal("10"), null)
                        .balanceAfter().compareTo(new BigDecimal("22410.00")) == 0);
        check("admin sees all customers (at least 3)", admin.getAllCustomers().size() >= 3);
        check("admin sees all accounts (at least 6)", admin.getAllAccounts().size() >= 6);
        List<Transaction> monitor = admin.monitorTransactions(null, null, null);
        check("admin monitor covers several accounts",
                monitor.stream().map(Transaction::accountNumber).distinct().count() >= 3);
        List<Transaction> deposits = admin.monitorTransactions(null, null, TransactionType.DEPOSIT);
        check("admin type filter returns only deposits",
                !deposits.isEmpty() && deposits.stream().allMatch(t -> t.type() == TransactionType.DEPOSIT));
        refused("admin date range reversed", () -> admin.monitorTransactions(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null));
        refused("activating an unknown account", () -> {
            admin.setAccountStatus(999999, Status.ACTIVE);
            return null;
        });

        System.out.println("== Concurrency: row locks must stop overdrafts");
        Account race = accounts.openAccount(jane.userId(), AccountType.SAVINGS, new BigDecimal("100"));
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            results.add(pool.submit(() -> {
                try {
                    tx.withdraw(jane.userId(), race.accountId(), new BigDecimal("30"), "Race withdrawal");
                    return true;
                } catch (BankingException e) {
                    return false;
                }
            }));
        }
        int succeeded = 0;
        for (Future<Boolean> f : results) {
            if (f.get()) succeeded++;
        }
        pool.shutdown();
        Account after = accounts.getAccounts(jane.userId()).stream()
                .filter(a -> a.accountId() == race.accountId()).findFirst().orElseThrow();
        check("10 concurrent withdrawals of 30.00 from 100.00: exactly 3 succeed", succeeded == 3);
        check("final balance is 10.00 and never negative", after.balance().compareTo(new BigDecimal("10.00")) == 0);

        System.out.println();
        System.out.println(fails == 0 ? "ALL " + passes + " INTEGRATION CHECKS PASSED"
                : passes + " passed, " + fails + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
