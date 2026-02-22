package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.request.CancelTransactionRequest;
import com.challengebank.transaction.model.dto.request.CreateTransactionRequest;
import com.challengebank.transaction.model.dto.request.ReverseTransactionRequest;
import com.challengebank.transaction.model.dto.response.TransactionPageResponse;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransactionStatusResponse;
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.service.TransactionService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.LocalDateTime;
import java.util.UUID;

@Path("/v1/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransactionController {

    @Inject
    TransactionService transactionService;

    @Inject
    JsonWebToken jwt;

    @GET
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getAllTransactions(
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size,
            @QueryParam("status") TransactionStatus status,
            @QueryParam("transactionType") TransactionType transactionType,
            @QueryParam("startDate") String startDate,
            @QueryParam("endDate") String endDate) {

        LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate) : null;
        LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate) : null;

        TransactionPageResponse response = transactionService.getAllTransactions(
                page, size, status, transactionType, start, end);
        return Response.ok(response).build();
    }

    @POST
    @RolesAllowed("ROLE_ADMIN")
    public Response createTransaction(@Valid CreateTransactionRequest request) {
        String initiatedBy = jwt.getSubject();
        TransactionResponse response = transactionService.createTransaction(request, initiatedBy);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @GET
    @Path("/{transactionId}")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getTransactionById(@PathParam("transactionId") UUID transactionId) {
        TransactionResponse response = transactionService.getTransactionById(transactionId);
        return Response.ok(response).build();
    }

    @GET
    @Path("/{transactionId}/status")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getTransactionStatus(@PathParam("transactionId") UUID transactionId) {
        TransactionStatusResponse response = transactionService.getTransactionStatus(transactionId);
        return Response.ok(response).build();
    }

    @POST
    @Path("/{transactionId}/cancel")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response cancelTransaction(@PathParam("transactionId") UUID transactionId,
                                       CancelTransactionRequest request) {
        TransactionResponse response = transactionService.cancelTransaction(transactionId, request);
        return Response.ok(response).build();
    }

    @POST
    @Path("/{transactionId}/reverse")
    @RolesAllowed("ROLE_ADMIN")
    public Response reverseTransaction(@PathParam("transactionId") UUID transactionId,
                                        @Valid ReverseTransactionRequest request) {
        String initiatedBy = jwt.getSubject();
        TransactionResponse response = transactionService.reverseTransaction(transactionId, request, initiatedBy);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }
}
