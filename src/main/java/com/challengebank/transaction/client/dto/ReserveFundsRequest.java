package com.challengebank.transaction.client.dto;

public class ReserveFundsRequest {

    public double amount;
    public String description;
    public Integer expirationMinutes;

    public ReserveFundsRequest() {
    }

    public ReserveFundsRequest(double amount, String description, Integer expirationMinutes) {
        this.amount = amount;
        this.description = description;
        this.expirationMinutes = expirationMinutes;
    }
}
