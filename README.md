# Лабораторная работа: Банковская система

Многопоточная банковская система на Java с консольным управлением и журналом операций.

## Архитектура системы

### Диаграмма классов
```mermaid
classDiagram
    class BankService {
        <<interface>>
        +createAccount(initialBalance: BigDecimal) int
        +deposit(accountId: int, amount: BigDecimal) boolean
        +withdraw(accountId: int, amount: BigDecimal) boolean
        +transfer(fromAccountId: int, toAccountId: int, amount: BigDecimal) boolean
        +getBalance(accountId: int) BigDecimal
        +getAllBalances() Map~Integer,BigDecimal~
        +getTotalBalance() BigDecimal
    }
    class Bank {
        -ConcurrentHashMap~Integer,Account~ accounts
        -AtomicInteger accountIdGenerator
        -TransactionLogger logger
    }
    class Account {
        -int id
        -BigDecimal balance
        -ReentrantLock lock
        +deposit(amount: BigDecimal)
        +withdraw(amount: BigDecimal) boolean
    }
    class TransactionLogger {
        <<interface>>
        +log(transaction: Transaction)
        +getAllTransactions() List~Transaction~
        +getByAccountId(accountId: int) List~Transaction~
        +getLastTransactions(limit: int) List~Transaction~
        +saveToFile(filePath: String)
    }
    class BankTransactionLogger {
        -ConcurrentLinkedQueue~Transaction~ transactions
        -AtomicLong totalCount
        -AtomicLong successCount
        -AtomicLong failedCount
    }
    class Transaction {
        -long id
        -LocalDateTime timestamp
        -TransactionType type
        -Integer fromAccountId
        -Integer toAccountId
        -BigDecimal amount
        -TransactionStatus status
    }
    class ConsoleUI {
        -BankService bank
        -TransactionLogger logger
        +start()
    }
    class Main {
        +main(args: String[])
    }
    class SimulationTest {
        +main(args: String[])
    }

    BankService <|.. Bank
    TransactionLogger <|.. BankTransactionLogger
    Bank --> Account
    Bank --> TransactionLogger
    BankTransactionLogger --> Transaction
    ConsoleUI --> BankService
    ConsoleUI --> TransactionLogger
    Main --> ConsoleUI
    Main --> Bank
    Main --> BankTransactionLogger
    SimulationTest --> Bank
    SimulationTest --> BankTransactionLogger
```

### Инструкция пользователя

Проект написан на Java и не требует сторонних библиотек. Для запуска консольного интерфейса нужно запустить класс bank.Main, а для проверки многопоточной работы — класс bank.SimulationTest.

После запуска Main в консоли открывается текстовое меню. Нужное действие выбирается вводом цифры от 0 до 9. Суммы можно вводить как через точку, так и через запятую (например, 150.50 или 150,50).

Доступные операции:
1. Создать счёт — открывает новый счёт с указанным начальным балансом (не меньше 0) и выдаёт ему номер.
2. Показать все счета и общий баланс — выводит список всех счетов и общую сумму денег в банке.
3. Проверить баланс счёта — показывает текущий остаток по номеру счёта.
4. Пополнить счёт — зачисляет указанную сумму на счёт.
5. Снять средства — списывает деньги со счёта. Если средств не хватает, операция отклоняется и баланс в минус не уходит.
6. Перевести между счетами — переводит деньги с одного счёта на другой. При переводе блокировки счетов всегда берутся по возрастанию их номеров, чтобы потоки не зависали при встречных переводах.
7. Статистика и последние транзакции — показывает количество всех, успешных и отклонённых операций, а также может вывести последние записи журнала.
8. История операций по счёту — выводит все операции, в которых участвовал выбранный счёт.
9. Сохранить журнал транзакций в файл — записывает историю всех операций в текстовый файл (если просто нажать Enter, создастся transactions.log).
0. Выход — завершает программу.

### Проверка многопоточной работы

Чтобы проверить, что при одновременных переводах не теряются деньги и потоки не блокируют друг друга, был написан тест SimulationTest. В нём создаётся 10 счетов по 1000.00 на каждом (всего 10000.00 в банке), после чего 10 потоков одновременно выполняют по 1000 случайных переводов на сумму от 1 до 200.

Результаты запуска:
- время работы: 49 мс, все потоки завершились без зависаний;
- общая сумма до переводов: 10000.00;
- общая сумма после переводов: 10000.00;
- счетов с отрицательным балансом: нет;
- записей в журнале: 10000 (8219 успешных и 1781 отклонённая — например, при нехватке средств или попытке перевода самому себе).

Вывод: при параллельной работе общая сумма в банке не меняется, балансы не уходят в минус, а все 10000 операций без потерь попадают в журнал.

### Вклад участников в проект

1. Сафронов Станислав (25-кнт4) (ветки main, console_ui) Координация работы команды, настройка репозитория и веток. Проектирование общих интерфейсов и моделей транзакций. Реализация консольного интерфейса (ConsoleUI, Main) и теста многопоточных переводов (SimulationTest). Слияние веток в общий проект и оформление README.
2. Хисамутдинов Владимир (25-кнт6) (ветка bank_core) Разработка основной логики банка и синхронизации потоков. Реализация класса счёта (Account) с собственной блокировкой и сервиса Bank с защитой от взаимных блокировок, проверкой остатка и корректным подсчётом общего баланса.
3. Шашнин Арсений (25-кнт3) (ветка transaction_logger) Реализация потокобезопасного журнала транзакций (BankTransactionLogger). Хранение истории операций, подсчёт статистики, поиск операций по номеру счёта, вывод последних записей и сохранение журнала в файл.