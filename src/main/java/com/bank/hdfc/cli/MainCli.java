package com.bank.hdfc.cli;

import com.bank.hdfc.models.Account;
import com.bank.hdfc.models.Customer;
import com.bank.hdfc.models.Transaction;
import com.bank.hdfc.service.BankService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

public class MainCli {

    private final Scanner scanner = new Scanner(System.in);
    private final BankService bank = BankService.getInstance();

    public void run() {
        System.out.println("=== Welcome to HDFC CLI Bank (demo) ===");

        try {
            bank.loadFromDisk();
            System.out.println("[loaded saved data if present]");
        } catch (Exception e) {
            System.out.println("[no saved data found or load failed: " + e.getMessage() + "]");
        }

        boolean running = true;
        while (running) {
            printMenu();
            String cmd = scanner.nextLine().trim().toLowerCase();
            try {
                switch (cmd) {
                    case "1": createCustomerFlow(); break;
                    case "2": createAccountFlow(); break;
                    case "3": depositFlow(); break;
                    case "4": withdrawFlow(); break;
                    case "5": transferFlow(); break;
                    case "6": listCustomers(); break;
                    case "7": listAccounts(); break;
                    case "8": showAccountDetails(); break;
                    case "9": concurrentTransferDemo(); break;
                    case "save": save(); break;
                    case "exit": running = false; break;
                    default: System.out.println("Unknown command. Try again."); break;
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }

        try {
            bank.saveToDisk();
            System.out.println("Saved data. Bye!");
        } catch (Exception e) {
            System.out.println("Failed to save data: " + e.getMessage());
        } finally {
            bank.shutdown();
        }
    }

    private void printMenu() {
        System.out.println("\nChoose an option:");
        System.out.println("1) Create customer");
        System.out.println("2) Create account (savings/checking)");
        System.out.println("3) Deposit");
        System.out.println("4) Withdraw");
        System.out.println("5) Transfer");
        System.out.println("6) List customers");
        System.out.println("7) List accounts");
        System.out.println("8) Show account details & transactions");
        System.out.println("9) Demo: concurrent transfers (multithreading)");
        System.out.println("save) Save now");
        System.out.println("exit) Exit");
        System.out.print("> ");
    }

    private void createCustomerFlow() {
        System.out.print("Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        Customer c = bank.createCustomer(name, email);
        System.out.println("Created: " + c);
    }

    private void createAccountFlow() {
        System.out.print("Customer ID: ");
        String customerId = scanner.nextLine().trim();
        Optional<Customer> maybe = bank.getCustomer(customerId);
        if (!maybe.isPresent()) {
            System.out.println("Customer not found");
            return;
        }
        System.out.print("Type (savings/checking): ");
        String type = scanner.nextLine().trim().toLowerCase();
        System.out.print("Initial balance (e.g. 1000.00): ");
        BigDecimal initial = new BigDecimal(scanner.nextLine().trim());
        if ("savings".equals(type)) {
            System.out.print("Interest rate (e.g. 0.03): ");
            BigDecimal rate = new BigDecimal(scanner.nextLine().trim());
            Account a = bank.createSavingsAccount(customerId, initial, rate);
            System.out.println("Created: " + a);
        } else {
            Account a = bank.createCheckingAccount(customerId, initial);
            System.out.println("Created: " + a);
        }
    }

    private void depositFlow() {
        System.out.print("Account ID: ");
        String acc = scanner.nextLine().trim();
        System.out.print("Amount: ");
        BigDecimal amt = new BigDecimal(scanner.nextLine().trim());
        Transaction t = bank.deposit(acc, amt, "CLI deposit");
        System.out.println("Deposit recorded: " + t);
    }

    private void withdrawFlow() {
        System.out.print("Account ID: ");
        String acc = scanner.nextLine().trim();
        System.out.print("Amount: ");
        BigDecimal amt = new BigDecimal(scanner.nextLine().trim());
        Transaction t = bank.withdraw(acc, amt, "CLI withdrawal");
        System.out.println("Withdrawal recorded: " + t);
    }

    private void transferFlow() {
        System.out.print("From account ID: ");
        String from = scanner.nextLine().trim();
        System.out.print("To account ID: ");
        String to = scanner.nextLine().trim();
        System.out.print("Amount: ");
        BigDecimal amt = new BigDecimal(scanner.nextLine().trim());
        Transaction t = bank.transfer(from, to, amt, "CLI transfer");
        System.out.println("Transfer recorded: " + t);
    }

    private void listCustomers() {
        List<Customer> cs = bank.listAllCustomers();
        cs.forEach(System.out::println);
    }

    private void listAccounts() {
        List<Account> as = bank.listAllAccounts();
        as.forEach(System.out::println);
    }

    private void showAccountDetails() {
        System.out.print("Account ID: ");
        String id = scanner.nextLine().trim();
        Optional<Account> maybe = bank.getAccount(id);
        if (!maybe.isPresent()) {
            System.out.println("Account not found");
            return;
        }
        Account a = maybe.get();
        System.out.println(a);
        List<Transaction> tx = bank.getTransactionHistory(id);
        System.out.println("Last " + Math.min(tx.size(), 10) + " transactions:");
        IntStream.range(0, Math.min(tx.size(), 10))
                .mapToObj(i -> tx.get(tx.size() - 1 - i))
                .forEach(System.out::println);
    }

    private void concurrentTransferDemo() throws Exception {
        System.out.println("Concurrent transfer demo will create 2 accounts and run multiple transfers in parallel.");
        Customer c1 = bank.createCustomer("Demo A", "a@demo");
        Customer c2 = bank.createCustomer("Demo B", "b@demo");
        Account a1 = bank.createCheckingAccount(c1.getId(), new BigDecimal("10000.00"));
        Account a2 = bank.createCheckingAccount(c2.getId(), new BigDecimal("1000.00"));
        System.out.println("Accounts created:");
        System.out.println(a1);
        System.out.println(a2);

        List<BankService.TransferRequest> requests = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            requests.add(new BankService.TransferRequest(a1.getId(), a2.getId(), new BigDecimal("100.00"), "batch transfer " + i));
            if (i % 3 == 0) {
                requests.add(new BankService.TransferRequest(a2.getId(), a1.getId(), new BigDecimal("50.00"), "reverse " + i));
            }
        }

        List<Future<Transaction>> futures = bank.performConcurrentTransfers(requests);
        int success = 0;
        for (Future<Transaction> f : futures) {
            try {
                Transaction t = f.get();
                success++;
            } catch (Exception ex) {
                System.out.println("A transfer failed: " + ex.getMessage());
            }
        }
        System.out.println("Concurrent transfers attempted: " + futures.size() + ", succeeded: " + success);
        System.out.println("Final balances:");
        System.out.println(bank.getAccount(a1.getId()).get());
        System.out.println(bank.getAccount(a2.getId()).get());
    }

    private void save() {
        try {
            bank.saveToDisk();
            System.out.println("Saved to disk.");
        } catch (Exception e) {
            System.out.println("Save failed: " + e.getMessage());
        }
    }
}
