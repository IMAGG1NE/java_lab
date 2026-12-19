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

/**
 * Потокобезопасная реализация журнала банковских транзакций.
 * Для хранения записей используется неблокирующая очередь, а для статистики — атомарные счётчики.
 */
public class BankTransactionLogger implements TransactionLogger {

    // Очередь всех записанных транзакций в порядке поступления
    private final ConcurrentLinkedQueue<Transaction> transactions = new ConcurrentLinkedQueue<>();
    // Потокобезопасные счётчики общего числа операций, успешных и отклонённых
    private final AtomicLong totalCount = new AtomicLong(0);
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);

    public BankTransactionLogger() {
    }

    // Запись транзакции в журнал и обновление счётчиков статистики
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

    // Получение неизменяемой копии всех записей журнала
    @Override
    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(transactions));
    }

    // Поиск всех операций, в которых указанный счёт выступал отправителем или получателем
    @Override
    public List<Transaction> getByAccountId(int accountId) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction tx : transactions) {
            // Безопасное сравнение с учётом того, что одно из полей может быть null
            if (Objects.equals(tx.getFromAccountId(), accountId)
                    || Objects.equals(tx.getToAccountId(), accountId)) {
                result.add(tx);
            }
        }
        return result;
    }

    // Получение последних записей журнала в количестве не более limit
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

    // Получение общего числа записанных транзакций
    @Override
    public long getTotalCount() {
        return totalCount.get();
    }

    // Получение числа успешно выполненных транзакций
    @Override
    public long getSuccessCount() {
        return successCount.get();
    }

    // Получение числа отклонённых транзакций
    @Override
    public long getFailedCount() {
        return failedCount.get();
    }

    // Сохранение всех записей журнала в текстовый файл в кодировке UTF-8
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