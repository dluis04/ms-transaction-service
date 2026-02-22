package com.challengebank.transaction.exception;

public class InvalidTransactionOperationException extends RuntimeException {

    public InvalidTransactionOperationException(String message) {
        super(message);
    }
}
