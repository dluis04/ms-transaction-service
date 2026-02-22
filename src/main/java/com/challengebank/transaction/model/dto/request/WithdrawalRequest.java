package com.challengebank.transaction.model.dto.request;

import com.challengebank.transaction.model.enums.WithdrawalMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class WithdrawalRequest {

    @NotBlank(message = "Account number is required")
    @Pattern(regexp = "^[0-9]{10,20}$", message = "Invalid account number format")
    public String accountNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    public Double amount;

    public String currency = "USD";

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    public String description;

    @Size(max = 100, message = "Reference number cannot exceed 100 characters")
    public String referenceNumber;

    public WithdrawalMethod withdrawalMethod;
}
