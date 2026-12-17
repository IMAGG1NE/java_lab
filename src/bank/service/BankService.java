package bank.service;

import java.math.BigDecimal;
import java.util.Map;

public interface BankService {
    /** Создаёт счёт с начальным балансом (>= 0) и возвращает его ID. */
    int createAccount(BigDecimal initialBalance);

    /** Пополняет счёт. Возвращает true при успехе. */
    boolean deposit(int accountId, BigDecimal amount);

    /** Снимает средства со счёта. Возвращает true при успехе. */
    boolean withdraw(int accountId, BigDecimal amount);

    /** Переводит средства между счетами. Возвращает true при успехе. */
    boolean transfer(int fromAccountId, int toAccountId, BigDecimal amount);

    /** Возвращает баланс счёта или null, если счёт не найден. */
    BigDecimal getBalance(int accountId);

    /** Возвращает снимок всех счетов: ID -> баланс. */
    Map<Integer, BigDecimal> getAllBalances();

    /** Потокобезопасно возвращает общую сумму денег на всех счетах банка. */
    BigDecimal getTotalBalance();
}