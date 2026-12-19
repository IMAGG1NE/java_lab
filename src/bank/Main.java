package bank;

import bank.service.Bank;
import bank.service.BankService;
import bank.service.BankTransactionLogger;
import bank.service.TransactionLogger;

public class Main {
    public static void main(String[] args) {
        TransactionLogger logger = new BankTransactionLogger();
        BankService bank = new Bank(logger);
        ConsoleUI ui = new ConsoleUI(bank, logger);
        ui.start();
    }
}