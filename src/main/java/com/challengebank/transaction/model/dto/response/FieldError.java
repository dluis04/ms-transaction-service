package com.challengebank.transaction.model.dto.response;

public class FieldError {

    public String field;
    public String message;

    public FieldError(String field, String message) {
        this.field = field;
        this.message = message;
    }
}
