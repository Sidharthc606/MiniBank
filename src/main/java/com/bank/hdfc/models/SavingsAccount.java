package com.bank.hdfc.models;

import com.bank.hdfc.enums.TransactionType;

import java.math.BigDecimal;

public class SavingsAccount extends Account{

    private static final long serialVersionUID = 1L;

    private final BigDecimal interestRate;

    public SavingsAccount(String id, String customerId, BigDecimal initialBalance, BigDecimal interestRate) {
        super(id, customerId, initialBalance);
        this.interestRate = interestRate == null ? BigDecimal.ZERO : interestRate;
    }

    public BigDecimal getInterestRate() { return interestRate; }

    public void applyInterest() {
        getLock().lock();
        try {
            BigDecimal interest = balance.multiply(interestRate);
            balance = balance.add(interest);
            addTransaction(new Transaction(TransactionType.FEE, null, id, interest, "Interest credited"));
        } finally {
            getLock().unlock();
        }
    }
}
