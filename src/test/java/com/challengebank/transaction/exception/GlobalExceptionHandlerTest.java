package com.challengebank.transaction.exception;

import com.challengebank.transaction.model.dto.response.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    GlobalExceptionHandler handler;

    @Mock
    UriInfo uriInfo;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        lenient().when(uriInfo.getPath()).thenReturn("/v1/transactions");
    }

    @Test
    void testHandleTransactionNotFound() {
        TransactionNotFoundException ex = new TransactionNotFoundException("Transaction not found: 123");

        RestResponse<ErrorResponse> response = handler.handleTransactionNotFound(ex, uriInfo);

        assertEquals(404, response.getStatus());
        assertNotNull(response.getEntity());
        assertEquals("Not Found", response.getEntity().error);
        assertEquals("Transaction not found: 123", response.getEntity().message);
    }

    @Test
    void testHandleInsufficientFunds() {
        InsufficientFundsException ex = new InsufficientFundsException("Insufficient funds");

        RestResponse<ErrorResponse> response = handler.handleInsufficientFunds(ex, uriInfo);

        assertEquals(409, response.getStatus());
        assertEquals("Conflict", response.getEntity().error);
    }

    @Test
    void testHandleInvalidOperation() {
        InvalidTransactionOperationException ex = new InvalidTransactionOperationException("Cannot cancel");

        RestResponse<ErrorResponse> response = handler.handleInvalidOperation(ex, uriInfo);

        assertEquals(400, response.getStatus());
        assertEquals("Bad Request", response.getEntity().error);
    }

    @Test
    void testHandleAccountServiceException() {
        AccountServiceException ex = new AccountServiceException("Account not found");

        RestResponse<ErrorResponse> response = handler.handleAccountServiceException(ex, uriInfo);

        assertEquals(404, response.getStatus());
        assertEquals("Not Found", response.getEntity().error);
    }

    @Test
    void testHandleConstraintViolation() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("createTransaction.request.amount");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("Amount must be greater than zero");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        RestResponse<ErrorResponse> response = handler.handleConstraintViolation(ex, uriInfo);

        assertEquals(400, response.getStatus());
        assertNotNull(response.getEntity().errors);
        assertFalse(response.getEntity().errors.isEmpty());
        assertEquals("amount", response.getEntity().errors.get(0).field);
    }

    @Test
    void testHandleConstraintViolation_noPathDot() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("amount");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("Required");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        RestResponse<ErrorResponse> response = handler.handleConstraintViolation(ex, uriInfo);

        assertEquals(400, response.getStatus());
        assertEquals("amount", response.getEntity().errors.get(0).field);
    }

    @Test
    void testHandleIllegalArgument() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid argument");

        RestResponse<ErrorResponse> response = handler.handleIllegalArgument(ex, uriInfo);

        assertEquals(400, response.getStatus());
        assertEquals("Invalid argument", response.getEntity().message);
    }

    @Test
    void testHandleGenericException() {
        Exception ex = new RuntimeException("Unexpected error");

        RestResponse<ErrorResponse> response = handler.handleGenericException(ex, uriInfo);

        assertEquals(500, response.getStatus());
        assertEquals("Internal Server Error", response.getEntity().error);
    }

    @Test
    void testHandleTransactionNotFound_nullUriInfo() {
        TransactionNotFoundException ex = new TransactionNotFoundException("Not found");

        RestResponse<ErrorResponse> response = handler.handleTransactionNotFound(ex, null);

        assertEquals(404, response.getStatus());
        assertEquals("", response.getEntity().path);
    }
}
