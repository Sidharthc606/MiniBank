package com.bank.hdfc.config;

import java.nio.file.Path;
import java.nio.file.Paths;

public class AppConfig {

    public static final Path DATA_DIR = Paths.get(System.getProperty("user.dir"), ".hdfc_cli_bank");
    public static final Path DATA_FILE = DATA_DIR.resolve("bankdata.ser");

    public static final String CURRENCY = "INR";
}
