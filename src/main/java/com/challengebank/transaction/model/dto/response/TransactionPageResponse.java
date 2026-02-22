package com.challengebank.transaction.model.dto.response;

import java.util.List;

public class TransactionPageResponse {

    public List<TransactionResponse> content;
    public int page;
    public int size;
    public long totalElements;
    public int totalPages;
}
