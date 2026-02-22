package com.challengebank.transaction.client;

import com.challengebank.transaction.client.dto.AccountResponse;
import com.challengebank.transaction.client.dto.AccountValidationResponse;
import com.challengebank.transaction.client.dto.BalanceResponse;
import com.challengebank.transaction.client.dto.FundsValidationResponse;
import com.challengebank.transaction.client.dto.ReservationResponse;
import com.challengebank.transaction.client.dto.ReserveFundsRequest;
import com.challengebank.transaction.client.dto.UpdateBalanceRequest;
import com.challengebank.transaction.client.dto.ValidateFundsRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.annotation.RegisterClientHeaders;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;
import java.util.UUID;

@RegisterRestClient(configKey = "account-service")
@RegisterClientHeaders
@Path("/v1/accounts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface AccountServiceClient {

    @GET
    @Path("/{accountNumber}/validate")
    AccountValidationResponse validateAccount(@PathParam("accountNumber") String accountNumber);

    @POST
    @Path("/validate/funds")
    FundsValidationResponse validateFunds(ValidateFundsRequest request);

    @GET
    @Path("/{accountNumber}/balance")
    BalanceResponse getBalance(@PathParam("accountNumber") String accountNumber);

    @POST
    @Path("/{accountNumber}/balance/update")
    BalanceResponse updateBalance(@PathParam("accountNumber") String accountNumber,
                                  UpdateBalanceRequest request);

    @POST
    @Path("/{accountNumber}/reserve")
    ReservationResponse reserveFunds(@PathParam("accountNumber") String accountNumber,
                                     ReserveFundsRequest request);

    @POST
    @Path("/{accountNumber}/reserve/{reservationId}/release")
    void releaseFunds(@PathParam("accountNumber") String accountNumber,
                      @PathParam("reservationId") UUID reservationId);

    @GET
    @Path("/customer/{customerId}")
    List<AccountResponse> getAccountsByCustomer(@PathParam("customerId") UUID customerId);
}
