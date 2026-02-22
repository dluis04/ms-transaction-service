package com.challengebank.transaction.model.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class TransferRequest {

    @NotBlank(message = "Source account number is required")
    @Pattern(regexp = "^[0-9]{10,20}$", message = "Invalid source account number format")
    public String sourceAccountNumber;

    @NotBlank(message = "Destination account number is required")
    @Pattern(regexp = "^[0-9]{10,20}$", message = "Invalid destination account number format")
    public String destinationAccountNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    public Double amount;

    public String currency = "USD";

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    public String description;

    @Size(max = 100, message = "Reference number cannot exceed 100 characters")
    public String referenceNumber;

    public LocalDateTime scheduledDate;
}
