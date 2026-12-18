package bank.service;

import bank.model.Account;
import bank.model.Transaction;
import bank.model.TransactionStatus;
import bank.model.TransactionType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Потокобезопасная реализация банковского сервиса.
 *
 * <p>Каждый счёт имеет собственную блокировку. При переводе блокировки
 * двух счетов захватываются в порядке возрастания идентификаторов, что
 * предотвращает взаимную блокировку потоков.</p>
 */
public class Bank implements BankService {

    private final ConcurrentHashMap<Integer, Account> accounts = new ConcurrentHashMap<>();
    private final AtomicInteger accountIdGenerator = new AtomicInteger(1);
    private final TransactionLogger logger;

    /**
     * Создаёт банк с указанным журналом транзакций.
     *
     * @param logger журнал транзакций
     * @throws NullPointerException если журнал равен null
     */
    public Bank(TransactionLogger logger) {
        this.logger = Objects.requireNonNull(logger, "Журнал транзакций не может быть null");
    }

    /**
     * Создаёт новый счёт с начальным балансом.
     *
     * @param initialBalance начальный неотрицательный баланс
     * @return идентификатор созданного счёта
     * @throws IllegalArgumentException если баланс равен null или отрицателен
     */
    @Override
    public int createAccount(BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть null или отрицательным");
        }

        int accountId = accountIdGenerator.getAndIncrement();
        Account account = new Account(accountId, initialBalance);
        accounts.put(accountId, account);
        return accountId;
    }

    /**
     * Пополняет указанный счёт.
     *
     * @param accountId идентификатор счёта
     * @param amount положительная сумма пополнения
     * @return {@code true}, если операция выполнена успешно
     */
    @Override
    public boolean deposit(int accountId, BigDecimal amount) {
        if (!isPositiveAmount(amount)) {
            logTransaction(TransactionType.DEPOSIT, null, accountId, amount,
                    TransactionStatus.INVALID_AMOUNT);
            return false;
        }

        Account account = accounts.get(accountId);
        if (account == null) {
            logTransaction(TransactionType.DEPOSIT, null, accountId, amount,
                    TransactionStatus.ACCOUNT_NOT_FOUND);
            return false;
        }

        account.getLock().lock();
        try {
            account.deposit(amount);
        } finally {
            account.getLock().unlock();
        }

        logTransaction(TransactionType.DEPOSIT, null, accountId, amount,
                TransactionStatus.SUCCESS);
        return true;
    }

    /**
     * Снимает средства с указанного счёта при достаточном балансе.
     *
     * @param accountId идентификатор счёта
     * @param amount положительная сумма снятия
     * @return {@code true}, если операция выполнена успешно
     */
    @Override
    public boolean withdraw(int accountId, BigDecimal amount) {
        if (!isPositiveAmount(amount)) {
            logTransaction(TransactionType.WITHDRAW, accountId, null, amount,
                    TransactionStatus.INVALID_AMOUNT);
            return false;
        }

        Account account = accounts.get(accountId);
        if (account == null) {
            logTransaction(TransactionType.WITHDRAW, accountId, null, amount,
                    TransactionStatus.ACCOUNT_NOT_FOUND);
            return false;
        }

        boolean withdrawn;
        account.getLock().lock();
        try {
            withdrawn = account.withdraw(amount);
        } finally {
            account.getLock().unlock();
        }

        TransactionStatus status = withdrawn
                ? TransactionStatus.SUCCESS
                : TransactionStatus.INSUFFICIENT_FUNDS;
        logTransaction(TransactionType.WITHDRAW, accountId, null, amount, status);
        return withdrawn;
    }

    /**
     * Переводит средства между двумя разными счетами.
     *
     * <p>Для предотвращения deadlock блокировки обоих счетов всегда
     * захватываются в порядке возрастания их идентификаторов.</p>
     *
     * @param fromAccountId идентификатор счёта отправителя
     * @param toAccountId идентификатор счёта получателя
     * @param amount положительная сумма перевода
     * @return {@code true}, если перевод выполнен успешно
     */
    @Override
    public boolean transfer(int fromAccountId, int toAccountId, BigDecimal amount) {
        if (!isPositiveAmount(amount)) {
            logTransaction(TransactionType.TRANSFER, fromAccountId, toAccountId, amount,
                    TransactionStatus.INVALID_AMOUNT);
            return false;
        }

        if (fromAccountId == toAccountId) {
            logTransaction(TransactionType.TRANSFER, fromAccountId, toAccountId, amount,
                    TransactionStatus.SAME_ACCOUNT);
            return false;
        }

        Account fromAccount = accounts.get(fromAccountId);
        Account toAccount = accounts.get(toAccountId);
        if (fromAccount == null || toAccount == null) {
            logTransaction(TransactionType.TRANSFER, fromAccountId, toAccountId, amount,
                    TransactionStatus.ACCOUNT_NOT_FOUND);
            return false;
        }

        Account firstLock = fromAccountId < toAccountId ? fromAccount : toAccount;
        Account secondLock = fromAccountId < toAccountId ? toAccount : fromAccount;
        boolean transferred;

        firstLock.getLock().lock();
        try {
            secondLock.getLock().lock();
            try {
                transferred = fromAccount.withdraw(amount);
                if (transferred) {
                    toAccount.deposit(amount);
                }
            } finally {
                secondLock.getLock().unlock();
            }
        } finally {
            firstLock.getLock().unlock();
        }

        TransactionStatus status = transferred
                ? TransactionStatus.SUCCESS
                : TransactionStatus.INSUFFICIENT_FUNDS;
        logTransaction(TransactionType.TRANSFER, fromAccountId, toAccountId, amount, status);
        return transferred;
    }

    /**
     * Возвращает баланс указанного счёта.
     *
     * @param accountId идентификатор счёта
     * @return баланс счёта или {@code null}, если счёт не найден
     */
    @Override
    public BigDecimal getBalance(int accountId) {
        Account account = accounts.get(accountId);
        if (account == null) {
            return null;
        }

        account.getLock().lock();
        try {
            return account.getBalance();
        } finally {
            account.getLock().unlock();
        }
    }

    /**
     * Возвращает согласованный снимок балансов всех счетов,
     * отсортированный по идентификатору счёта.
     *
     * @return новая карта идентификаторов и соответствующих балансов
     */
    @Override
    public Map<Integer, BigDecimal> getAllBalances() {
        List<Account> lockedAccounts = lockAllAccounts();
        try {
            Map<Integer, BigDecimal> balances = new TreeMap<>();
            for (Account account : lockedAccounts) {
                balances.put(account.getId(), account.getBalance());
            }
            return balances;
        } finally {
            unlockAccountsInReverseOrder(lockedAccounts);
        }
    }

    /**
     * Возвращает согласованную общую сумму денег на всех счетах.
     *
     * <p>Все счета блокируются по возрастанию идентификаторов, поэтому
     * параллельные переводы не могут изменить баланс в середине подсчёта.</p>
     *
     * @return точная сумма балансов всех счетов
     */
    @Override
    public BigDecimal getTotalBalance() {
        List<Account> lockedAccounts = lockAllAccounts();
        try {
            BigDecimal total = BigDecimal.ZERO;
            for (Account account : lockedAccounts) {
                total = total.add(account.getBalance());
            }
            return total;
        } finally {
            unlockAccountsInReverseOrder(lockedAccounts);
        }
    }

    /**
     * Проверяет, что сумма не равна null и строго больше нуля.
     *
     * @param amount проверяемая сумма
     * @return {@code true}, если сумма допустима
     */
    private boolean isPositiveAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Создаёт и передаёт журналу запись об операции.
     *
     * @param type тип банковской операции
     * @param fromAccountId идентификатор счёта отправителя или null
     * @param toAccountId идентификатор счёта получателя или null
     * @param amount сумма операции
     * @param status результат операции
     */
    private void logTransaction(
            TransactionType type,
            Integer fromAccountId,
            Integer toAccountId,
            BigDecimal amount,
            TransactionStatus status) {
        logger.log(new Transaction(type, fromAccountId, toAccountId, amount, status));
    }

    /**
     * Захватывает блокировки всех существующих счетов по возрастанию id.
     *
     * @return список заблокированных счетов в порядке захвата
     */
    private List<Account> lockAllAccounts() {
        List<Account> orderedAccounts = new ArrayList<>(accounts.values());
        orderedAccounts.sort(Comparator.comparingInt(Account::getId));

        List<Account> lockedAccounts = new ArrayList<>(orderedAccounts.size());
        try {
            for (Account account : orderedAccounts) {
                account.getLock().lock();
                lockedAccounts.add(account);
            }
            return lockedAccounts;
        } catch (RuntimeException | Error exception) {
            unlockAccountsInReverseOrder(lockedAccounts);
            throw exception;
        }
    }

    /**
     * Освобождает переданные блокировки в обратном порядке их захвата.
     *
     * @param lockedAccounts список заблокированных счетов
     */
    private void unlockAccountsInReverseOrder(List<Account> lockedAccounts) {
        for (int i = lockedAccounts.size() - 1; i >= 0; i--) {
            lockedAccounts.get(i).getLock().unlock();
        }
    }
}
