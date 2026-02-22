package com.challengebank.transaction.client.dto;

import java.util.UUID;

public class AccountResponse {

    public UUID accountId;
    public String accountNumber;
    public UUID customerId;
    public String accountType;
    public double balance;
    public double availableBalance;
    public String currency;
    public String status;
}
