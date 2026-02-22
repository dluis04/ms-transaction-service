package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.response.DailyReportResponse;
import com.challengebank.transaction.model.dto.response.TransactionSummaryResponse;
import com.challengebank.transaction.service.ReportService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Path("/v1/transactions/reports")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ReportController {

    @Inject
    ReportService reportService;

    @GET
    @Path("/summary")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getTransactionSummary(
            @QueryParam("accountNumber") String accountNumber,
            @QueryParam("customerId") String customerId,
            @QueryParam("startDate") String startDate,
            @QueryParam("endDate") String endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("startDate and endDate are required");
        }

        LocalDateTime start = LocalDateTime.parse(startDate);
        LocalDateTime end = LocalDateTime.parse(endDate);

        TransactionSummaryResponse response = reportService.getSummary(accountNumber, customerId, start, end);
        return Response.ok(response).build();
    }

    @GET
    @Path("/daily")
    @RolesAllowed({"ROLE_USER", "ROLE_ADMIN"})
    public Response getDailyReport(
            @QueryParam("startDate") String startDate,
            @QueryParam("endDate") String endDate,
            @QueryParam("accountNumber") String accountNumber) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("startDate and endDate are required");
        }

        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);

        DailyReportResponse response = reportService.getDailyReport(start, end, accountNumber);
        return Response.ok(response).build();
    }
}
