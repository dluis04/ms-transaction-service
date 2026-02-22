package com.challengebank.transaction.service;

import com.challengebank.transaction.client.AccountServiceClient;
import com.challengebank.transaction.client.dto.AccountValidationResponse;
import com.challengebank.transaction.client.dto.BalanceResponse;
import com.challengebank.transaction.client.dto.FundsValidationResponse;
import com.challengebank.transaction.client.dto.UpdateBalanceRequest;
import com.challengebank.transaction.client.dto.ValidateFundsRequest;
import com.challengebank.transaction.exception.AccountServiceException;
import com.challengebank.transaction.exception.InsufficientFundsException;
import com.challengebank.transaction.kafka.TransactionEventProducer;
import com.challengebank.transaction.mapper.TransactionMapper;
import com.challengebank.transaction.model.dto.request.DepositRequest;
import com.challengebank.transaction.model.dto.request.TransferRequest;
import com.challengebank.transaction.model.dto.request.WithdrawalRequest;
import com.challengebank.transaction.model.dto.response.TransactionResponse;
import com.challengebank.transaction.model.dto.response.TransferValidationResponse;
import com.challengebank.transaction.model.entity.Transaction;
import com.challengebank.transaction.model.enums.DepositMethod;
import com.challengebank.transaction.model.enums.WithdrawalMethod;
import com.challengebank.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    AccountServiceClient accountServiceClient;

    @Mock
    TransactionRepository transactionRepository;

    @Mock
    TransactionMapper transactionMapper;

    @Mock
    TransactionEventProducer eventProducer;

    @InjectMocks
    TransferService transferService;

    private AccountValidationResponse validAccount;
    private FundsValidationResponse sufficientFunds;
    private BalanceResponse balanceResponse;

    @BeforeEach
    void setUp() {
        transferService.transferFeeRate = 0.0025;
        transferService.depositFeeFlatRate = 0.0;
        transferService.withdrawalFeeFlatRate = 0.0;

        validAccount = new AccountValidationResponse();
        validAccount.valid = true;
        validAccount.status = "ACTIVE";

        sufficientFunds = new FundsValidationResponse();
        sufficientFunds.valid = true;
        sufficientFunds.availableBalance = 10000.0;

        balanceResponse = new BalanceResponse();
        balanceResponse.availableBalance = 10000.0;
    }

    @Test
    void testExecuteTransfer_success() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;
        request.currency = "USD";

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateAccount("2222222222222222")).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any(ValidateFundsRequest.class))).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any(UpdateBalanceRequest.class)))
                .thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        TransactionResponse result = transferService.executeTransfer(request, "user@bank.com");

        assertNotNull(result);
        verify(transactionRepository, atLeast(2)).persist(any(Transaction.class));
        verify(eventProducer).publishCompleted(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_defaultCurrency() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 500.0;
        request.currency = null;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any())).thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        transferService.executeTransfer(request, "user@bank.com");

        verify(transactionRepository, atLeast(2)).persist(argThat((Transaction t) -> "USD".equals(t.currency)));
    }

    @Test
    void testExecuteTransfer_sourceAccountNotFound() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "9999999999999999";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Account not found"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_sourceAccountNotActive() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        AccountValidationResponse inactive = new AccountValidationResponse();
        inactive.valid = false;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(inactive);

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_destinationAccountNotFound() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "9999999999999999";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Not found"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_insufficientFunds() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 50000.0;

        FundsValidationResponse insufficient = new FundsValidationResponse();
        insufficient.valid = false;
        insufficient.availableBalance = 100.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(insufficient);

        assertThrows(InsufficientFundsException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_debitFails() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(eq("1111111111111111"), any()))
                .thenThrow(new RuntimeException("Debit failed"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteTransfer_creditFailsWithSuccessfulReversal() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(eq("1111111111111111"), any())).thenReturn(balanceResponse);
        when(accountServiceClient.updateBalance(eq("2222222222222222"), any()))
                .thenThrow(new RuntimeException("Credit failed"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
        // Verify reversal was attempted
        verify(accountServiceClient, times(2)).updateBalance(eq("1111111111111111"), any());
    }

    @Test
    void testExecuteTransfer_creditFailsWithFailedReversal() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any()))
                .thenThrow(new RuntimeException("All updates failed"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeTransfer(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testValidateTransfer_valid() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.getBalance("1111111111111111")).thenReturn(balanceResponse);

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertTrue(response.valid);
        assertEquals(1000.0, response.amount);
        assertEquals(10000.0, response.availableBalance);
        assertTrue(response.validationErrors.isEmpty());
    }

    @Test
    void testValidateTransfer_sourceNotFound() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "9999999999999999";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Not found"));
        when(accountServiceClient.validateAccount("2222222222222222")).thenReturn(validAccount);

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertFalse(response.valid);
        assertFalse(response.validationErrors.isEmpty());
    }

    @Test
    void testValidateTransfer_destinationNotFound() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "9999999999999999";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Not found"));

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertFalse(response.valid);
    }

    @Test
    void testValidateTransfer_sourceNotValid() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        AccountValidationResponse invalid = new AccountValidationResponse();
        invalid.valid = false;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(invalid);
        when(accountServiceClient.validateAccount("2222222222222222")).thenReturn(validAccount);

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertFalse(response.valid);
    }

    @Test
    void testValidateTransfer_insufficientBalance() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 50000.0;

        BalanceResponse lowBalance = new BalanceResponse();
        lowBalance.availableBalance = 100.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.getBalance("1111111111111111")).thenReturn(lowBalance);

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertFalse(response.valid);
        assertFalse(response.validationErrors.isEmpty());
    }

    @Test
    void testValidateTransfer_balanceFetchFails() {
        TransferRequest request = new TransferRequest();
        request.sourceAccountNumber = "1111111111111111";
        request.destinationAccountNumber = "2222222222222222";
        request.amount = 1000.0;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.getBalance("1111111111111111"))
                .thenThrow(new RuntimeException("Balance fetch failed"));

        TransferValidationResponse response = transferService.validateTransfer(request);

        assertFalse(response.valid);
    }

    @Test
    void testExecuteDeposit_success() {
        DepositRequest request = new DepositRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 500.0;
        request.currency = "USD";
        request.depositMethod = DepositMethod.ATM;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.updateBalance(anyString(), any())).thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        TransactionResponse result = transferService.executeDeposit(request, "user@bank.com");

        assertNotNull(result);
        verify(eventProducer).publishCompleted(any(Transaction.class));
    }

    @Test
    void testExecuteDeposit_defaultCurrency() {
        DepositRequest request = new DepositRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 500.0;
        request.currency = null;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.updateBalance(anyString(), any())).thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        transferService.executeDeposit(request, "user@bank.com");

        verify(transactionRepository, atLeast(1)).persist(argThat((Transaction t) -> "USD".equals(t.currency)));
    }

    @Test
    void testExecuteDeposit_accountNotFound() {
        DepositRequest request = new DepositRequest();
        request.accountNumber = "9999999999999999";
        request.amount = 500.0;

        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Not found"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeDeposit(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteDeposit_accountNotActive() {
        DepositRequest request = new DepositRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 500.0;

        AccountValidationResponse inactive = new AccountValidationResponse();
        inactive.valid = false;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(inactive);

        assertThrows(AccountServiceException.class,
                () -> transferService.executeDeposit(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteDeposit_creditFails() {
        DepositRequest request = new DepositRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 500.0;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.updateBalance(anyString(), any()))
                .thenThrow(new RuntimeException("Credit failed"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeDeposit(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteWithdrawal_success() {
        WithdrawalRequest request = new WithdrawalRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 200.0;
        request.currency = "USD";
        request.withdrawalMethod = WithdrawalMethod.ATM;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any())).thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        TransactionResponse result = transferService.executeWithdrawal(request, "user@bank.com");

        assertNotNull(result);
        verify(eventProducer).publishCompleted(any(Transaction.class));
    }

    @Test
    void testExecuteWithdrawal_defaultCurrency() {
        WithdrawalRequest request = new WithdrawalRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 200.0;
        request.currency = null;

        when(accountServiceClient.validateAccount(anyString())).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any())).thenReturn(balanceResponse);
        when(transactionMapper.toResponse(any(Transaction.class))).thenReturn(new TransactionResponse());

        transferService.executeWithdrawal(request, "user@bank.com");

        verify(transactionRepository, atLeast(1)).persist(argThat((Transaction t) -> "USD".equals(t.currency)));
    }

    @Test
    void testExecuteWithdrawal_accountNotFound() {
        WithdrawalRequest request = new WithdrawalRequest();
        request.accountNumber = "9999999999999999";
        request.amount = 200.0;

        when(accountServiceClient.validateAccount("9999999999999999"))
                .thenThrow(new RuntimeException("Not found"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeWithdrawal(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteWithdrawal_insufficientFunds() {
        WithdrawalRequest request = new WithdrawalRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 50000.0;

        FundsValidationResponse insufficient = new FundsValidationResponse();
        insufficient.valid = false;
        insufficient.availableBalance = 100.0;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(insufficient);

        assertThrows(InsufficientFundsException.class,
                () -> transferService.executeWithdrawal(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }

    @Test
    void testExecuteWithdrawal_debitFails() {
        WithdrawalRequest request = new WithdrawalRequest();
        request.accountNumber = "1111111111111111";
        request.amount = 200.0;

        when(accountServiceClient.validateAccount("1111111111111111")).thenReturn(validAccount);
        when(accountServiceClient.validateFunds(any())).thenReturn(sufficientFunds);
        when(accountServiceClient.updateBalance(anyString(), any()))
                .thenThrow(new RuntimeException("Debit failed"));

        assertThrows(AccountServiceException.class,
                () -> transferService.executeWithdrawal(request, "user@bank.com"));
        verify(eventProducer).publishFailed(any(Transaction.class));
    }
}
