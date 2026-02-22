package com.challengebank.transaction.model.dto.response;

import java.util.List;

public class TransferValidationResponse {

    public boolean valid;
    public String sourceAccountNumber;
    public String destinationAccountNumber;
    public double amount;
    public double estimatedFee;
    public double totalAmount;
    public double availableBalance;
    public List<String> validationErrors;
    public String message;
}
