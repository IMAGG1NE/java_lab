package bank.service;

import bank.model.Transaction;
import bank.model.TransactionStatus;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

public class BankTransactionLogger implements TransactionLogger {

    private final ConcurrentLinkedQueue<Transaction> transactions = new ConcurrentLinkedQueue<>();
    private final AtomicLong totalCount = new AtomicLong(0);
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);

    public BankTransactionLogger() {
    }

    @Override
    public void log(Transaction transaction) {
        if (transaction == null) {
            return;
        }

        transactions.add(transaction);
        totalCount.incrementAndGet();

        if (transaction.getStatus() == TransactionStatus.SUCCESS) {
            successCount.incrementAndGet();
        } else {
            failedCount.incrementAndGet();
        }
    }

    @Override
    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(transactions));
    }

    @Override
    public List<Transaction> getByAccountId(int accountId) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction tx : transactions) {
            if (Objects.equals(tx.getFromAccountId(), accountId)
                    || Objects.equals(tx.getToAccountId(), accountId)) {
                result.add(tx);
            }
        }
        return result;
    }

    @Override
    public List<Transaction> getLastTransactions(int limit) {
        if (limit <= 0) {
            return Collections.emptyList();
        }

        List<Transaction> all = new ArrayList<>(transactions);
        if (all.size() <= limit) {
            return all;
        }

        return new ArrayList<>(all.subList(all.size() - limit, all.size()));
    }

    @Override
    public long getTotalCount() {
        return totalCount.get();
    }

    @Override
    public long getSuccessCount() {
        return successCount.get();
    }

    @Override
    public long getFailedCount() {
        return failedCount.get();
    }

    @Override
    public void saveToFile(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Путь к файлу не может быть null или пустым");
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                Path.of(filePath), StandardCharsets.UTF_8)) {

            for (Transaction tx : new ArrayList<>(transactions)) {
                writer.write(tx.toString());
                writer.newLine();
            }
        }
    }
}