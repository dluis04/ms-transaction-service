package com.challengebank.transaction.client.dto;

public class UpdateBalanceRequest {

    public double amount;
    public String operation;
    public String description;

    public UpdateBalanceRequest() {
    }

    public UpdateBalanceRequest(double amount, String operation, String description) {
        this.amount = amount;
        this.operation = operation;
        this.description = description;
    }
}
