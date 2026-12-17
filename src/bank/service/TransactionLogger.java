package bank.service;

import bank.model.Transaction;
import java.io.IOException;
import java.util.List;

public interface TransactionLogger {
    void log(Transaction transaction);

    List<Transaction> getAllTransactions();

    List<Transaction> getByAccountId(int accountId);

    List<Transaction> getLastTransactions(int limit);

    long getTotalCount();

    long getSuccessCount();

    long getFailedCount();

    void saveToFile(String filePath) throws IOException;
}