package com.challengebank.transaction.client.dto;

public class FundsValidationResponse {

    public boolean valid;
    public String accountNumber;
    public double requestedAmount;
    public double availableBalance;
    public String message;
}
