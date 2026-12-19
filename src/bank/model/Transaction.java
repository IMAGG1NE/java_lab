package bank.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Неизменяемая запись о банковской операции.
 * Идентификатор и время создания присваиваются автоматически.
 */
public final class Transaction {
    // Потокобезопасный счётчик для выдачи уникальных идентификаторов транзакций
    private static final AtomicLong ID_GENERATOR = new AtomicLong(1);
    // Формат даты и времени для вывода в журнал и файл
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final long id;
    private final LocalDateTime timestamp;
    private final TransactionType type;
    // Идентификатор отправителя (null при пополнении)
    private final Integer fromAccountId;
    // Идентификатор получателя (null при снятии)
    private final Integer toAccountId;
    private final BigDecimal amount;
    private final TransactionStatus status;

    /**
     * Создание записи о транзакции с автоматическим назначением ID и времени операции.
     *
     * @param type          тип операции
     * @param fromAccountId идентификатор счёта отправителя (null для DEPOSIT)
     * @param toAccountId   идентификатор счёта получателя (null для WITHDRAW)
     * @param amount        сумма операции
     * @param status        итоговый статус выполнения операции
     */
    public Transaction(TransactionType type,
                       Integer fromAccountId,
                       Integer toAccountId,
                       BigDecimal amount,
                       TransactionStatus status) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.timestamp = LocalDateTime.now();
        this.type = type;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.status = status;
    }

    public long getId() {
        return id;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public TransactionType getType() {
        return type;
    }

    public Integer getFromAccountId() {
        return fromAccountId;
    }

    public Integer getToAccountId() {
        return toAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    // Форматирование записи транзакции в одну строку для вывода в консоль и файл
    @Override
    public String toString() {
        String details = switch (type) {
            case DEPOSIT -> "Пополнение #" + toAccountId;
            case WITHDRAW -> "Снятие с #" + fromAccountId;
            case TRANSFER -> "Перевод #" + fromAccountId + " -> #" + toAccountId;
        };
        return String.format("[%d] %s | %s | %s | %s",
                id, timestamp.format(FORMATTER), details, amount, status);
    }
}