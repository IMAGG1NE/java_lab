package bank.model;

import java.math.BigDecimal;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Представляет банковский счёт с индивидуальной блокировкой.
 *
 * <p>Изменение и чтение баланса должны выполняться под блокировкой,
 * возвращаемой методом {@link #getLock()}.</p>
 */
public class Account {

    private final int id;
    private BigDecimal balance;
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * Создаёт счёт с указанным идентификатором и начальным балансом.
     *
     * @param id уникальный идентификатор счёта
     * @param initialBalance начальный баланс, неотрицательное значение
     * @throws IllegalArgumentException если начальный баланс равен null или отрицателен
     */
    public Account(int id, BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть null или отрицательным");
        }

        this.id = id;
        this.balance = initialBalance;
    }

    /**
     * Возвращает идентификатор счёта.
     *
     * @return идентификатор счёта
     */
    public int getId() {
        return id;
    }

    /**
     * Возвращает блокировку счёта для синхронизации операций в банковском сервисе.
     *
     * @return индивидуальная блокировка счёта
     */
    public ReentrantLock getLock() {
        return lock;
    }

    /**
     * Возвращает текущий баланс.
     *
     * <p>Вызывающий код обязан предварительно захватить блокировку счёта.</p>
     *
     * @return текущий баланс
     */
    public BigDecimal getBalance() {
        return balance;
    }

    /**
     * Пополняет счёт на указанную сумму.
     *
     * <p>Вызывающий код обязан удерживать блокировку счёта.</p>
     *
     * @param amount положительная сумма пополнения
     * @throws IllegalArgumentException если сумма равна null или не положительна
     */
    public void deposit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма пополнения должна быть положительной");
        }

        balance = balance.add(amount);
    }

    /**
     * Снимает указанную сумму со счёта, если средств достаточно.
     *
     * <p>Вызывающий код обязан удерживать блокировку счёта.</p>
     *
     * @param amount положительная сумма снятия
     * @return {@code true}, если снятие выполнено; иначе {@code false}
     * @throws IllegalArgumentException если сумма равна null или не положительна
     */
    public boolean withdraw(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма снятия должна быть положительной");
        }

        if (balance.compareTo(amount) < 0) {
            return false;
        }

        balance = balance.subtract(amount);
        return true;
    }
}
