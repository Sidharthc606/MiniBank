package com.bank.hdfc.service;

import com.bank.hdfc.config.AppConfig;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class PersistenceService {

    public static void save(BankData data) throws IOException {
        Path dir = AppConfig.DATA_DIR;
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new BufferedOutputStream(
                Files.newOutputStream(AppConfig.DATA_FILE)
        ))) {
            oos.writeObject(data);
        }
    }

    public static Optional<BankData> load() throws IOException, ClassNotFoundException {
        Path file = AppConfig.DATA_FILE;
        if (!Files.exists(file)) return Optional.empty();
        try (ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(
                Files.newInputStream(file)
        ))) {
            Object o = ois.readObject();
            if (o instanceof BankData) {
                return Optional.of((BankData) o);
            } else {
                return Optional.empty();
            }
        }
    }
}
