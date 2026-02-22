package com.challengebank.transaction.controller;

import com.challengebank.transaction.client.AccountServiceClient;
import com.challengebank.transaction.client.dto.AccountResponse;
import com.challengebank.transaction.exception.AccountServiceException;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.service.TransactionService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Path("/v1/transactions/history")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class HistoryController {

    @Inject
    TransactionService transactionService;

    @Inject
    @RestClient
    AccountServiceClient accountServiceClient;

    @GET
    @Path("/account/{accountNumber}")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getHistoryByAccount(
            @PathParam("accountNumber") String accountNumber,
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size,
            @QueryParam("startDate") String startDate,
            @QueryParam("endDate") String endDate,
            @QueryParam("transactionType") TransactionType transactionType) {

        LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate) : null;
        LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate) : null;

        TransactionPageResponse response = transactionService.getHistoryByAccount(
                accountNumber, page, size, start, end, transactionType);
        return Response.ok(response).build();
    }

    @GET
    @Path("/customer/{customerId}")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getHistoryByCustomer(
            @PathParam("customerId") UUID customerId,
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size,
            @QueryParam("startDate") String startDate,
            @QueryParam("endDate") String endDate) {

        List<AccountResponse> accounts;
        try {
            accounts = accountServiceClient.getAccountsByCustomer(customerId);
        } catch (Exception e) {
            throw new AccountServiceException("Customer not found or has no accounts: " + customerId);
        }

        if (accounts == null || accounts.isEmpty()) {
            throw new AccountServiceException("No accounts found for customer: " + customerId);
        }

        List<String> accountNumbers = accounts.stream()
                .map(a -> a.accountNumber)
                .toList();

        LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate) : null;
        LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate) : null;

        TransactionPageResponse response = transactionService.getHistoryByCustomer(
                accountNumbers, page, size, start, end);
        return Response.ok(response).build();
    }
}
