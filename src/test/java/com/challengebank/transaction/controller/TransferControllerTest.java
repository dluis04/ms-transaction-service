package com.challengebank.transaction.controller;

import com.challengebank.transaction.model.dto.request.DepositRequest;
import com.challengebank.transaction.model.dto.request.TransferRequest;
import com.challengebank.transaction.model.dto.request.WithdrawalRequest;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransferValidationResponse;
import com.challengebank.transaction.service.TransferService;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferControllerTest {

    @Mock
    TransferService transferService;

    @Mock
    JsonWebToken jwt;

    @InjectMocks
    TransferController controller;

    @BeforeEach
    void setUp() {
        lenient().when(jwt.getSubject()).thenReturn("user@bank.com");
    }

    @Test
    void testExecuteTransfer() {
        TransferRequest request = new TransferRequest();
        TransactionResponse expected = new TransactionResponse();

        when(transferService.executeTransfer(request, "user@bank.com")).thenReturn(expected);

        Response response = controller.executeTransfer(request);

        assertEquals(201, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testValidateTransfer() {
        TransferRequest request = new TransferRequest();
        TransferValidationResponse expected = new TransferValidationResponse();

        when(transferService.validateTransfer(request)).thenReturn(expected);

        Response response = controller.validateTransfer(request);

        assertEquals(200, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testExecuteDeposit() {
        DepositRequest request = new DepositRequest();
        TransactionResponse expected = new TransactionResponse();

        when(transferService.executeDeposit(request, "user@bank.com")).thenReturn(expected);

        Response response = controller.executeDeposit(request);

        assertEquals(201, response.getStatus());
        assertSame(expected, response.getEntity());
    }

    @Test
    void testExecuteWithdrawal() {
        WithdrawalRequest request = new WithdrawalRequest();
        TransactionResponse expected = new TransactionResponse();

        when(transferService.executeWithdrawal(request, "user@bank.com")).thenReturn(expected);

        Response response = controller.executeWithdrawal(request);

        assertEquals(201, response.getStatus());
        assertSame(expected, response.getEntity());
    }
}
