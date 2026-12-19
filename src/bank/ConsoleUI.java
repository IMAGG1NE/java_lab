package bank;

import bank.model.Transaction;
import bank.service.BankService;
import bank.service.TransactionLogger;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Консольный интерфейс для взаимодействия пользователя с банковской системой.
 */
public class ConsoleUI {
    private final BankService bank;
    private final TransactionLogger logger;
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Создаёт консольный интерфейс на основе банковского сервиса и журнала транзакций.
     *
     * @param bank   сервис для выполнения операций со счетами
     * @param logger журнал для просмотра и сохранения истории операций
     */
    public ConsoleUI(BankService bank, TransactionLogger logger) {
        this.bank = bank;
        this.logger = logger;
    }

    /**
     * Запускает главный цикл работы с меню до выбора пункта выхода.
     */
    public void start() {
        System.out.println("=== Банковская система ===");
        boolean running = true;

        while (running) {
            printMenu();
            int choice = readInt("Выберите пункт: ");

            switch (choice) {
                case 1 -> handleCreateAccount();
                case 2 -> handleShowAllAccounts();
                case 3 -> handleCheckBalance();
                case 4 -> handleDeposit();
                case 5 -> handleWithdraw();
                case 6 -> handleTransfer();
                case 7 -> handleLoggerStats();
                case 8 -> handleAccountHistory();
                case 9 -> handleSaveLog();
                case 0 -> {
                    running = false;
                    System.out.println("Завершение работы.");
                }
                default -> System.out.println("Неизвестный пункт меню. Введите число от 0 до 9.");
            }
        }
    }

    // Выводит список доступных пунктов меню
    private void printMenu() {
        System.out.println("\n--- Меню ---");
        System.out.println("1. Создать счёт");
        System.out.println("2. Показать все счета и общий баланс");
        System.out.println("3. Проверить баланс счёта");
        System.out.println("4. Пополнить счёт");
        System.out.println("5. Снять средства");
        System.out.println("6. Перевести между счетами");
        System.out.println("7. Статистика и последние транзакции");
        System.out.println("8. История операций по счёту");
        System.out.println("9. Сохранить журнал транзакций в файл");
        System.out.println("0. Выход");
    }

    // Запрашивает начальный баланс и открывает новый счёт
    private void handleCreateAccount() {
        BigDecimal initial = readBigDecimal("Начальный баланс (>= 0): ");
        try {
            int id = bank.createAccount(initial);
            System.out.println("Создан счёт #" + id + " с балансом " + initial.toPlainString());
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка создания счёта: " + e.getMessage());
        }
    }

    // Выводит список всех открытых счетов и общую сумму денег в банке
    private void handleShowAllAccounts() {
        Map<Integer, BigDecimal> balances = bank.getAllBalances();
        if (balances.isEmpty()) {
            System.out.println("Счетов пока нет.");
            return;
        }
        System.out.println("Список счетов:");
        for (Map.Entry<Integer, BigDecimal> entry : balances.entrySet()) {
            System.out.printf("  Счёт #%d: %s%n", entry.getKey(), entry.getValue().toPlainString());
        }
        System.out.println("Общая сумма в банке: " + bank.getTotalBalance().toPlainString());
    }

    // Показывает текущий баланс выбранного счёта
    private void handleCheckBalance() {
        int id = readInt("ID счёта: ");
        BigDecimal balance = bank.getBalance(id);
        if (balance == null) {
            System.out.println("Счёт #" + id + " не найден.");
        } else {
            System.out.println("Баланс счёта #" + id + ": " + balance.toPlainString());
        }
    }

    // Пополняет выбранный счёт на введённую сумму
    private void handleDeposit() {
        int id = readInt("ID счёта: ");
        BigDecimal amount = readBigDecimal("Сумма пополнения: ");
        boolean ok = bank.deposit(id, amount);
        System.out.println(ok
                ? "Счёт #" + id + " успешно пополнен."
                : "Операция отклонена (проверьте ID счёта или сумму).");
    }

    // Снимает введённую сумму с выбранного счёта
    private void handleWithdraw() {
        int id = readInt("ID счёта: ");
        BigDecimal amount = readBigDecimal("Сумма снятия: ");
        boolean ok = bank.withdraw(id, amount);
        System.out.println(ok
                ? "Средства успешно сняты со счёта #" + id + "."
                : "Операция отклонена (недостаточно средств или неверные данные).");
    }

    // Выполняет перевод средств между двумя счетами
    private void handleTransfer() {
        int fromId = readInt("ID счёта отправителя: ");
        int toId = readInt("ID счёта получателя: ");
        BigDecimal amount = readBigDecimal("Сумма перевода: ");
        boolean ok = bank.transfer(fromId, toId, amount);
        System.out.println(ok
                ? "Перевод выполнен."
                : "Перевод отклонён (подробности в журнале транзакций).");
    }

    // Выводит общую статистику по операциям и при необходимости последние записи журнала
    private void handleLoggerStats() {
        System.out.println("Всего транзакций: " + logger.getTotalCount());
        System.out.println("Успешных:         " + logger.getSuccessCount());
        System.out.println("Отклонённых:      " + logger.getFailedCount());

        int limit = readInt("Сколько последних транзакций показать (0 — пропустить): ");
        if (limit > 0) {
            List<Transaction> last = logger.getLastTransactions(limit);
            if (last.isEmpty()) {
                System.out.println("Журнал пуст.");
            } else {
                last.forEach(System.out::println);
            }
        }
    }

    // Показывает все операции, в которых участвовал указанный счёт
    private void handleAccountHistory() {
        int id = readInt("ID счёта: ");
        List<Transaction> history = logger.getByAccountId(id);
        if (history.isEmpty()) {
            System.out.println("Операций по счёту #" + id + " не найдено.");
            return;
        }
        System.out.println("Найдено операций: " + history.size());
        history.forEach(System.out::println);
    }

    // Сохраняет весь журнал транзакций в указанный текстовый файл
    private void handleSaveLog() {
        System.out.print("Имя файла (Enter для transactions.log): ");
        String path = scanner.nextLine().trim();
        if (path.isEmpty()) {
            path = "transactions.log";
        }
        try {
            logger.saveToFile(path);
            System.out.println("Журнал сохранён в файл: " + path);
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Не удалось сохранить журнал: " + e.getMessage());
        }
    }

    // Считывает целое число из консоли, повторяя запрос при ошибочном вводе
    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Введите целое число.");
            }
        }
    }

    // Считывает денежную сумму из консоли, принимая точку и запятую в качестве разделителя
    private BigDecimal readBigDecimal(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().replace(',', '.');
            try {
                return new BigDecimal(line);
            } catch (NumberFormatException e) {
                System.out.println("Введите корректное число (например, 150.50).");
            }
        }
    }
}