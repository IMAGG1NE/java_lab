package bank;

import bank.service.Bank;
import bank.service.BankService;
import bank.service.BankTransactionLogger;
import bank.service.TransactionLogger;

import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Проверка работы банковской системы при одновременном выполнении множества случайных переводов.
 */
public class SimulationTest {

    /**
     * Создаёт счета, запускает параллельные переводы в нескольких потоках
     * и выводит результаты проверки сохранности балансов и журнала операций.
     *
     * @param args аргументы командной строки (не используются)
     * @throws InterruptedException если ожидание завершения потоков было прервано
     */
    public static void main(String[] args) throws InterruptedException {
        // Создание журнала операций и экземпляра банка
        TransactionLogger logger = new BankTransactionLogger();
        BankService bank = new Bank(logger);

        // Параметры проверки: число счетов, потоков и переводов в каждом потоке
        int accountsCount = 10;
        int threadsCount = 10;
        int transfersPerThread = 1000;

        // Открытие тестовых счетов с одинаковым начальным балансом
        int[] accountIds = new int[accountsCount];
        for (int i = 0; i < accountsCount; i++) {
            accountIds[i] = bank.createAccount(new BigDecimal("1000.00"));
        }

        // Сохранение общей суммы в банке до начала переводов и подготовка потоков
        BigDecimal totalBefore = bank.getTotalBalance();
        ExecutorService pool = Executors.newFixedThreadPool(threadsCount);
        long startTime = System.currentTimeMillis();

        // Запуск потоков для выполнения случайных переводов на сумму от 1 до 200
        for (int t = 0; t < threadsCount; t++) {
            pool.submit(() -> {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                for (int i = 0; i < transfersPerThread; i++) {
                    int fromId = accountIds[random.nextInt(accountsCount)];
                    int toId = accountIds[random.nextInt(accountsCount)];
                    BigDecimal amount = BigDecimal.valueOf(random.nextInt(1, 201));
                    bank.transfer(fromId, toId, amount);
                }
            });
        }

        // Завершение приёма новых задач и ожидание окончания работы всех потоков
        pool.shutdown();
        boolean finished = pool.awaitTermination(1, TimeUnit.MINUTES);
        long elapsedMs = System.currentTimeMillis() - startTime;

        // Проверка итоговой суммы и отсутствия отрицательных балансов
        BigDecimal totalAfter = bank.getTotalBalance();
        boolean hasNegative = bank.getAllBalances().values().stream()
                .anyMatch(balance -> balance.compareTo(BigDecimal.ZERO) < 0);
        boolean sumMatches = totalBefore.compareTo(totalAfter) == 0;

        // Вывод сводки по результатам проверки
        System.out.println("Завершено без зависания: " + finished + " (" + elapsedMs + " мс)");
        System.out.println("Общая сумма до:          " + totalBefore);
        System.out.println("Общая сумма после:       " + totalAfter);
        System.out.println("Сумма сохранилась:       " + sumMatches);
        System.out.println("Есть минусовые балансы:  " + hasNegative);
        System.out.println("Всего транзакций в логе: " + logger.getTotalCount()
                + " (успешных: " + logger.getSuccessCount()
                + ", отклонённых: " + logger.getFailedCount() + ")");
    }
}