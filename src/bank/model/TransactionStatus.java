package bank.model;

public enum TransactionStatus {
    SUCCESS,
    INSUFFICIENT_FUNDS,
    INVALID_AMOUNT,
    ACCOUNT_NOT_FOUND,
    SAME_ACCOUNT
}