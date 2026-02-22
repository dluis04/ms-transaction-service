package com.challengebank.transaction.model.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ReverseTransactionRequest {

    @NotBlank(message = "Reason is required")
    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    public String reason;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    public String notes;
}
