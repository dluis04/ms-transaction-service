package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.request.DepositRequest;
import com.challengebank.transaction.model.dto.request.TransferRequest;
import com.challengebank.transaction.model.dto.request.WithdrawalRequest;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransferValidationResponse;
import com.challengebank.transaction.service.TransferService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/v1/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransferController {

    @Inject
    TransferService transferService;

    @Inject
    JsonWebToken jwt;

    @POST
    @Path("/transfers")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response executeTransfer(@Valid TransferRequest request) {
        String initiatedBy = jwt.getSubject();
        TransactionResponse response = transferService.executeTransfer(request, initiatedBy);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @POST
    @Path("/transfers/validate")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response validateTransfer(@Valid TransferRequest request) {
        TransferValidationResponse response = transferService.validateTransfer(request);
        return Response.ok(response).build();
    }

    @POST
    @Path("/deposits")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response executeDeposit(@Valid DepositRequest request) {
        String initiatedBy = jwt.getSubject();
        TransactionResponse response = transferService.executeDeposit(request, initiatedBy);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    @POST
    @Path("/withdrawals")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response executeWithdrawal(@Valid WithdrawalRequest request) {
        String initiatedBy = jwt.getSubject();
        TransactionResponse response = transferService.executeWithdrawal(request, initiatedBy);
        return Response.status(Response.Status.CREATED).entity(response).build();
    }
}
