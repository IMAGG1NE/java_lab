# Лабораторная работа: Многопоточная банковская система

Потокобезопасная банковская система с защитой от взаимной блокировки, точными денежными расчётами и журналом транзакций.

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
        -lockAllAccounts() List~Account~
        -unlockAccountsInReverseOrder(lockedAccounts: List~Account~)
    }
    class Account {
        -int id
        -BigDecimal balance
        -ReentrantLock lock
        +getId() int
        +getLock() ReentrantLock
        +getBalance() BigDecimal
        +deposit(amount: BigDecimal)
        +withdraw(amount: BigDecimal) boolean
    }
    class TransactionLogger {
        <<interface>>
        +log(transaction: Transaction)
        +getAllTransactions() List~Transaction~
        +getByAccountId(accountId: int) List~Transaction~
        +getLastTransactions(limit: int) List~Transaction~
        +getTotalCount() long
        +getSuccessCount() long
        +getFailedCount() long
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
        +toString() String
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

Проект написан на Java и не требует установки сторонних сборщиков или библиотек.

- Для запуска интерактивного консольного приложения необходимо выполнить класс `bank.Main` (`src/bank/Main.java`).
- Для запуска многопоточного тестирования переводов необходимо выполнить класс `bank.SimulationTest` (`src/bank/SimulationTest.java`).

Управление в консольном режиме выполняется выбором номера пункта меню. Денежные суммы вводятся через точку или запятую (например, `150.50` или `150,50`).

1. **Создать счёт**
   Открывает новый банковский счёт с указанным начальным неотрицательным балансом и автоматически присваивает ему уникальный идентификатор.

2. **Показать все счета и общий баланс**
   Выводит отсортированный по ID список всех открытых счетов с их текущими балансами, а также согласованную общую сумму денежных средств в банке.

3. **Проверить баланс счёта**
   Запрашивает ID счёта и выводит его текущий остаток либо сообщение о том, что счёт не найден.

4. **Пополнить счёт**
   Зачисляет указанную положительную сумму на выбранный счёт и фиксирует операцию в журнале транзакций.

5. **Снять средства**
   Списывает указанную сумму со счёта при наличии достаточного остатка. Попытка уйти в отрицательный баланс отклоняется с записью статуса `INSUFFICIENT_FUNDS`.

6. **Перевести между счетами**
   Выполняет атомарный перевод средств со счёта отправителя на счёт получателя. Для предотвращения взаимной блокировки (`deadlock`) блокировки обоих счетов всегда захватываются в порядке возрастания их идентификаторов.

7. **Статистика и последние транзакции**
   Отображает общее количество зарегистрированных операций, число успешных и отклонённых транзакций, а также при необходимости выводит заданное количество последних записей журнала.

8. **История операций по счёту**
   Выводит все транзакции, в которых указанный счёт выступал отправителем или получателем.

9. **Сохранить журнал транзакций в файл**
   Экспортирует все записи журнала в текстовый файл в кодировке UTF-8 (по умолчанию `transactions.log`).

0. **Выход**
   Завершает работу консольного приложения.

### Результаты многопоточного тестирования

Для проверки корректности синхронизации, отсутствия взаимных блокировок и сохранности общей суммы денег проведено нагрузочное тестирование в классе `SimulationTest`.

**Условия тестирования:**
- Создано 10 счетов с начальным балансом `1000.00` на каждом (общая сумма в банке — `10000.00`).
- Запущено 10 параллельных потоков (`ExecutorService`), каждый из которых выполняет по 1 000 случайных переводов на сумму от 1 до 200 (всего 10 000 операций).

**Результаты замеров:**
- **Время выполнения:** 49 мс (завершено без зависания и deadlock).
- **Общая сумма до переводов:** `10000.00`.
- **Общая сумма после переводов:** `10000.00` (инвариант сохранения суммы выполнен).
- **Счета с отрицательным балансом:** отсутствуют (`false`).
- **Записи в журнале транзакций:** 10 000 из 10 000 (успешных: 8 219, отклонённых: 1 781).

**Вывод:** Упорядочивание блокировок по возрастанию ID счетов полностью исключает deadlock, денежные средства при конкурентных переводах не теряются и не уходят в минус, а неблокирующий журнал корректно фиксирует все операции без потерь.

### Вклад участников в проект

1. **Сафронов Станислав (25-кнт4)** (ветки `main`, `console_ui`): Координация работы команды, настройка репозитория и веток Git. Проектирование общих моделей и интерфейсов (`Transaction`, `TransactionType`, `TransactionStatus`, `BankService`, `TransactionLogger`). Разработка консольного интерфейса (`ConsoleUI`, `Main`) и многопоточного теста (`SimulationTest`). Объединение рабочих веток в единый проект и подготовка документации (`README.md`).
2. **Хисамутдинов Владимир (25-кнт6)** (ветка `bank_core`): Разработка ядра банковской системы и механизмов синхронизации. Реализация модели счёта с индивидуальной блокировкой (`Account`) и потокобезопасного сервиса `Bank` с защитой от deadlock, запретом отрицательных балансов и согласованным подсчётом общей суммы.
3. **Шашнин Арсений (25-кнт3)** (ветка `transaction_logger`): Реализация потокобезопасного журнала транзакций (`BankTransactionLogger`). Подсчёт статистики операций, фильтрация истории по идентификатору счёта, выборка последних записей и экспорт журнала в файл UTF-8.