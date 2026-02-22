package com.challengebank.transaction.model.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ErrorResponse {

    public LocalDateTime timestamp;
    public int status;
    public String error;
    public String message;
    public String path;
    public List<FieldError> errors;
    public UUID transactionId;
}
