package com.bank.hdfc.models;

import com.bank.hdfc.enums.TransactionType;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final TransactionType type;
    private final String fromAccountId;
    private final String toAccountId;
    private final BigDecimal amount;
    private final Instant timestamp;
    private final String note;

    public Transaction(TransactionType type, String fromAccountId, String toAccountId, BigDecimal amount, String note) {
        this.id = UUID.randomUUID().toString();
        this.type = Objects.requireNonNull(type);
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount == null ? BigDecimal.ZERO : amount;
        this.timestamp = Instant.now();
        this.note = note;
    }

    public String getId() { return id; }
    public TransactionType getType() { return type; }
    public String getFromAccountId() { return fromAccountId; }
    public String getToAccountId() { return toAccountId; }
    public BigDecimal getAmount() { return amount; }
    public Instant getTimestamp() { return timestamp; }
    public String getNote() { return note; }

    @Override
    public String toString() {
        return "Transaction{" +
                "id='" + id + '\'' +
                ", type=" + type +
                ", from='" + fromAccountId + '\'' +
                ", to='" + toAccountId + '\'' +
                ", amount=" + amount +
                ", timestamp=" + timestamp +
                ", note='" + note + '\'' +
                '}';
    }
}
