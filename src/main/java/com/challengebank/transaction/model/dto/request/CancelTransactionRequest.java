package com.challengebank.transaction.model.dto.request;

import jakarta.validation.constraints.Size;

public class CancelTransactionRequest {

    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    public String reason;
}
