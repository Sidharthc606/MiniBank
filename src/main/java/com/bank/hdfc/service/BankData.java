package com.bank.hdfc.service;

import com.bank.hdfc.models.Account;
import com.bank.hdfc.models.Customer;

import java.io.Serializable;
import java.util.Map;

public class BankData implements Serializable {

    private static final long serialVersionUID = 1L;

    public final Map<String, Customer> customers;
    public final Map<String, Account> accounts;

    public BankData(Map<String, Customer> customers, Map<String, Account> accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }
}
