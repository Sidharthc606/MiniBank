package com.bank.hdfc.service;

import com.bank.hdfc.enums.TransactionType;
import com.bank.hdfc.models.*;
import com.bank.hdfc.utils.IdGenerator;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class BankService {

    private static final BankService SINGLETON = new BankService();

    private final ConcurrentHashMap<String, Customer> customers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Account> accounts = new ConcurrentHashMap<>();

    private final List<Transaction> globalTransactions = Collections.synchronizedList(new ArrayList<>());

    private final ExecutorService executor = Executors.newCachedThreadPool();

    private BankService() {}

    public static BankService getInstance() {
        return SINGLETON;
    }

    public Customer createCustomer(String name, String email) {
        String id = IdGenerator.id();
        Customer c = new Customer(id, name, email);
        customers.put(id, c);
        return c;
    }

    public Account createSavingsAccount(String customerId, BigDecimal initialBalance, BigDecimal interestRate) {
        String id = IdGenerator.id();
        SavingsAccount acc = new SavingsAccount(id, customerId, initialBalance, interestRate);
        accounts.put(id, acc);
        return acc;
    }

    public Account createCheckingAccount(String customerId, BigDecimal initialBalance) {
        String id = IdGenerator.id();
        CurrentAccount acc = new CurrentAccount(id, customerId, initialBalance);
        accounts.put(id, acc);
        return acc;
    }

    public Optional<Customer> getCustomer(String id) {
        return Optional.ofNullable(customers.get(id));
    }

    public Optional<Account> getAccount(String id) {
        return Optional.ofNullable(accounts.get(id));
    }

    public List<Account> listAccountsForCustomer(String customerId) {
        return accounts.values().stream()
                .filter(a -> a.getCustomerId().equals(customerId))
                .collect(Collectors.toList());
    }

    public List<Customer> listAllCustomers() {
        return new ArrayList<>(customers.values());
    }

    public List<Account> listAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public Transaction deposit(String accountId, BigDecimal amount, String note) {
        Account a = accounts.get(accountId);
        if (a == null) throw new IllegalArgumentException("Account not found: " + accountId);
        Transaction t = new Transaction(TransactionType.DEPOSIT, null, accountId, amount, note);
        a.deposit(t);
        globalTransactions.add(t);
        return t;
    }

    public Transaction withdraw(String accountId, BigDecimal amount, String note) {
        Account a = accounts.get(accountId);
        if (a == null) throw new IllegalArgumentException("Account not found: " + accountId);
        Transaction t = new Transaction(TransactionType.WITHDRAWAL, accountId, null, amount, note);
        a.withdraw(t);
        globalTransactions.add(t);
        return t;
    }

    public Transaction transfer(String fromAccountId, String toAccountId, BigDecimal amount, String note) {
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Cannot transfer to same account");
        }
        Account from = accounts.get(fromAccountId);
        Account to = accounts.get(toAccountId);
        if (from == null || to == null) throw new IllegalArgumentException("Account not found");

        Account first = from.getId().compareTo(to.getId()) < 0 ? from : to;
        Account second = first == from ? to : from;

        first.getLock().lock();
        second.getLock().lock();

        try {
            Transaction withdrawTx = new Transaction(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, note);
            if (from.getBalance().compareTo(amount) < 0) {
                throw new IllegalStateException("Insufficient funds for transfer");
            }
            from.setBalance(from.getBalance().subtract(amount));
            to.setBalance(to.getBalance().add(amount));

            from.addTransaction(withdrawTx);
            to.addTransaction(withdrawTx);

            globalTransactions.add(withdrawTx);
            return withdrawTx;
        } finally {
            second.getLock().unlock();
            first.getLock().unlock();
        }
    }

    public List<Future<Transaction>> performConcurrentTransfers(List<TransferRequest> requests) {
        List<Callable<Transaction>> tasks = requests.stream()
                .map(req -> (Callable<Transaction>) () -> transfer(req.fromAccountId, req.toAccountId, req.amount, req.note))
                .collect(Collectors.toList());
        try {
            return executor.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Execution interrupted", e);
        }
    }

    public static class TransferRequest {
        public final String fromAccountId;
        public final String toAccountId;
        public final BigDecimal amount;
        public final String note;
        public TransferRequest(String fromAccountId, String toAccountId, BigDecimal amount, String note) {
            this.fromAccountId = fromAccountId;
            this.toAccountId = toAccountId;
            this.amount = amount;
            this.note = note;
        }
    }

    public List<Account> topAccountsByBalance(int n) {
        return accounts.values().stream()
                .sorted(Comparator.comparing(Account::getBalance).reversed())
                .limit(n)
                .collect(Collectors.toList());
    }

    public List<Transaction> getTransactionHistory(String accountId) {
        Account a = accounts.get(accountId);
        if (a == null) return Collections.emptyList();
        synchronized (a.getTransactions()) {
            return new ArrayList<>(a.getTransactions());
        }
    }

    public void saveToDisk() throws IOException {
        PersistenceService.save(new BankData(Collections.unmodifiableMap(customers), Collections.unmodifiableMap(accounts)));
    }

    public void loadFromDisk() throws IOException, ClassNotFoundException {
        Optional<BankData> maybe = PersistenceService.load();
        if (!maybe.isPresent()) return;
        BankData data = maybe.get();

        customers.clear();
        accounts.clear();

        customers.putAll(data.customers);
        accounts.putAll(data.accounts);
    }

    public void shutdown() {
        executor.shutdown();
    }
}
