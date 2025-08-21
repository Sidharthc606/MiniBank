package com.bank.hdfc.models;

import java.math.BigDecimal;

public class CurrentAccount extends Account{

    private static final long serialVersionUID = 1L;

    public CurrentAccount(String id, String customerId, BigDecimal initialBalance) {
        super(id, customerId, initialBalance);
    }
}
