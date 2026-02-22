package com.challengebank.transaction.client.dto;

public class ValidateFundsRequest {

    public String accountNumber;
    public double amount;

    public ValidateFundsRequest() {
    }

    public ValidateFundsRequest(String accountNumber, double amount) {
        this.accountNumber = accountNumber;
        this.amount = amount;
    }
}
