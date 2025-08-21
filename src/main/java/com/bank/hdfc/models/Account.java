package com.bank.hdfc.models;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

public abstract class Account implements Serializable {

    private static final long serialVersionUID = 1L;

    protected final String id;
    protected final String customerId;
    protected BigDecimal balance;
    protected final Instant createdAt;
    protected final List<Transaction> transactions = new ArrayList<>();

    protected transient ReentrantLock lock = new ReentrantLock();

    protected Account(String id, String customerId, BigDecimal initialBalance) {
        this.id = Objects.requireNonNull(id);
        this.customerId = Objects.requireNonNull(customerId);
        this.balance = initialBalance == null ? BigDecimal.ZERO : initialBalance;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public BigDecimal getBalance() { return balance; }
    public Instant getCreatedAt() { return createdAt; }
    public List<Transaction> getTransactions() { return transactions; }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public void addTransaction(Transaction t) {
        transactions.add(t);
    }

    public void deposit(Transaction t) {
        lock.lock();
        try {
            if (t.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Deposit amount must be > 0");
            }
            balance = balance.add(t.getAmount());
            addTransaction(t);
        } finally {
            lock.unlock();
        }
    }

    public void withdraw(Transaction t) {
        lock.lock();
        try {
            if (t.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Withdrawal amount must be > 0");
            }
            if (balance.compareTo(t.getAmount()) < 0) {
                throw new IllegalStateException("Insufficient funds");
            }
            balance = balance.subtract(t.getAmount());
            addTransaction(t);
        } finally {
            lock.unlock();
        }
    }

    public ReentrantLock getLock() {
        if (lock == null) lock = new ReentrantLock();
        return lock;
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "{" +
                "id='" + id + '\'' +
                ", customerId='" + customerId + '\'' +
                ", balance=" + balance +
                ", createdAt=" + createdAt +
                ", txCount=" + transactions.size() +
                '}';
    }

    private void readObject(ObjectInputStream ois) throws IOException, ClassNotFoundException {
        ois.defaultReadObject();
        lock = new ReentrantLock();
    }
}
