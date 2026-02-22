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
import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.model.enums.TransactionType;
import com.challengebank.transaction.repository.TransactionRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class TransferService {

    @Inject
    @RestClient
    AccountServiceClient accountServiceClient;

    @Inject
    TransactionRepository transactionRepository;

    @Inject
    TransactionMapper transactionMapper;

    @Inject
    TransactionEventProducer eventProducer;

    @ConfigProperty(name = "transaction.transfer.fee.rate", defaultValue = "0.0025")
    double transferFeeRate;

    @ConfigProperty(name = "transaction.deposit.fee.flat", defaultValue = "0.0")
    double depositFeeFlatRate;

    @ConfigProperty(name = "transaction.withdrawal.fee.flat", defaultValue = "0.0")
    double withdrawalFeeFlatRate;

    @Transactional
    public TransactionResponse executeTransfer(TransferRequest request, String initiatedBy) {
        double fee = Math.round(request.amount * transferFeeRate * 100.0) / 100.0;
        double totalAmount = request.amount + fee;

        Transaction transaction = createPendingTransaction(
                TransactionType.TRANSFER,
                request.sourceAccountNumber,
                request.destinationAccountNumber,
                request.amount,
                fee,
                totalAmount,
                request.currency != null ? request.currency : "USD",
                request.description,
                request.referenceNumber,
                initiatedBy);

        try {
            validateAccountActive(request.sourceAccountNumber);
            validateAccountActive(request.destinationAccountNumber);
            validateSufficientFunds(request.sourceAccountNumber, totalAmount);
        } catch (AccountServiceException | InsufficientFundsException e) {
            failTransaction(transaction, e.getMessage());
            eventProducer.publishFailed(transaction);
            throw e;
        }

        transaction.status = TransactionStatus.PROCESSING;
        transaction.processedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);

        try {
            accountServiceClient.updateBalance(request.sourceAccountNumber,
                    new UpdateBalanceRequest(totalAmount, "WITHDRAWAL",
                            "Transfer debit - Txn: " + transaction.transactionId));
        } catch (Exception e) {
            failTransaction(transaction, "Failed to debit source account: " + e.getMessage());
            eventProducer.publishFailed(transaction);
            throw new AccountServiceException("Failed to process transfer: " + e.getMessage(), e);
        }

        try {
            accountServiceClient.updateBalance(request.destinationAccountNumber,
                    new UpdateBalanceRequest(request.amount, "DEPOSIT",
                            "Transfer credit - Txn: " + transaction.transactionId));
        } catch (Exception e) {
            Log.errorf("Failed to credit destination account, reversing debit: %s", e.getMessage());
            try {
                accountServiceClient.updateBalance(request.sourceAccountNumber,
                        new UpdateBalanceRequest(totalAmount, "DEPOSIT",
                                "Transfer reversal - Txn: " + transaction.transactionId));
            } catch (Exception reverseEx) {
                Log.errorf("CRITICAL: Failed to reverse debit for transaction %s: %s",
                        transaction.transactionId, reverseEx.getMessage());
            }
            failTransaction(transaction, "Failed to credit destination account: " + e.getMessage());
            eventProducer.publishFailed(transaction);
            throw new AccountServiceException("Failed to complete transfer: " + e.getMessage(), e);
        }

        transaction.status = TransactionStatus.COMPLETED;
        transaction.completedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);
        eventProducer.publishCompleted(transaction);
        Log.infof("Transfer completed: %s -> %s, amount: %s %s",
                request.sourceAccountNumber, request.destinationAccountNumber,
                request.amount, request.currency);
        return transactionMapper.toResponse(transaction);
    }

    public TransferValidationResponse validateTransfer(TransferRequest request) {
        TransferValidationResponse response = new TransferValidationResponse();
        response.sourceAccountNumber = request.sourceAccountNumber;
        response.destinationAccountNumber = request.destinationAccountNumber;
        response.amount = request.amount;

        double fee = Math.round(request.amount * transferFeeRate * 100.0) / 100.0;
        response.estimatedFee = fee;
        response.totalAmount = request.amount + fee;

        List<String> errors = new ArrayList<>();

        try {
            AccountValidationResponse sourceValidation = accountServiceClient
                    .validateAccount(request.sourceAccountNumber);
            if (!sourceValidation.valid) {
                errors.add("Source account is not valid or active: " + request.sourceAccountNumber);
            }
        } catch (Exception e) {
            errors.add("Source account not found: " + request.sourceAccountNumber);
        }

        try {
            AccountValidationResponse destValidation = accountServiceClient
                    .validateAccount(request.destinationAccountNumber);
            if (!destValidation.valid) {
                errors.add("Destination account is not valid or active: " + request.destinationAccountNumber);
            }
        } catch (Exception e) {
            errors.add("Destination account not found: " + request.destinationAccountNumber);
        }

        double availableBalance = 0.0;
        if (errors.isEmpty()) {
            try {
                BalanceResponse balance = accountServiceClient.getBalance(request.sourceAccountNumber);
                availableBalance = balance.availableBalance;
                if (availableBalance < response.totalAmount) {
                    errors.add("Insufficient funds. Available: " + availableBalance
                            + ", Required: " + response.totalAmount);
                }
            } catch (Exception e) {
                errors.add("Unable to verify account balance");
            }
        }

        response.availableBalance = availableBalance;
        response.validationErrors = errors;
        response.valid = errors.isEmpty();
        response.message = errors.isEmpty()
                ? "Transfer can be processed successfully"
                : "Transfer cannot be processed: " + String.join("; ", errors);
        return response;
    }

    @Transactional
    public TransactionResponse executeDeposit(DepositRequest request, String initiatedBy) {
        double fee = depositFeeFlatRate;
        double totalAmount = request.amount + fee;

        Transaction transaction = createPendingTransaction(
                TransactionType.DEPOSIT,
                null,
                request.accountNumber,
                request.amount,
                fee,
                totalAmount,
                request.currency != null ? request.currency : "USD",
                request.description,
                request.referenceNumber,
                initiatedBy);
        transaction.depositMethod = request.depositMethod;

        try {
            validateAccountActive(request.accountNumber);
        } catch (AccountServiceException e) {
            failTransaction(transaction, e.getMessage());
            eventProducer.publishFailed(transaction);
            throw e;
        }

        transaction.status = TransactionStatus.PROCESSING;
        transaction.processedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);

        try {
            accountServiceClient.updateBalance(request.accountNumber,
                    new UpdateBalanceRequest(request.amount, "DEPOSIT",
                            "Deposit - Txn: " + transaction.transactionId));
        } catch (Exception e) {
            failTransaction(transaction, "Failed to credit account: " + e.getMessage());
            eventProducer.publishFailed(transaction);
            throw new AccountServiceException("Failed to process deposit: " + e.getMessage(), e);
        }

        transaction.status = TransactionStatus.COMPLETED;
        transaction.completedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);
        eventProducer.publishCompleted(transaction);
        Log.infof("Deposit completed: account %s, amount: %s", request.accountNumber, request.amount);
        return transactionMapper.toResponse(transaction);
    }

    @Transactional
    public TransactionResponse executeWithdrawal(WithdrawalRequest request, String initiatedBy) {
        double fee = withdrawalFeeFlatRate;
        double totalAmount = request.amount + fee;

        Transaction transaction = createPendingTransaction(
                TransactionType.WITHDRAWAL,
                request.accountNumber,
                null,
                request.amount,
                fee,
                totalAmount,
                request.currency != null ? request.currency : "USD",
                request.description,
                request.referenceNumber,
                initiatedBy);
        transaction.withdrawalMethod = request.withdrawalMethod;

        try {
            validateAccountActive(request.accountNumber);
            validateSufficientFunds(request.accountNumber, totalAmount);
        } catch (AccountServiceException | InsufficientFundsException e) {
            failTransaction(transaction, e.getMessage());
            eventProducer.publishFailed(transaction);
            throw e;
        }

        transaction.status = TransactionStatus.PROCESSING;
        transaction.processedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);

        try {
            accountServiceClient.updateBalance(request.accountNumber,
                    new UpdateBalanceRequest(totalAmount, "WITHDRAWAL",
                            "Withdrawal - Txn: " + transaction.transactionId));
        } catch (Exception e) {
            failTransaction(transaction, "Failed to debit account: " + e.getMessage());
            eventProducer.publishFailed(transaction);
            throw new AccountServiceException("Failed to process withdrawal: " + e.getMessage(), e);
        }

        transaction.status = TransactionStatus.COMPLETED;
        transaction.completedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);
        eventProducer.publishCompleted(transaction);
        Log.infof("Withdrawal completed: account %s, amount: %s", request.accountNumber, request.amount);
        return transactionMapper.toResponse(transaction);
    }

    private Transaction createPendingTransaction(TransactionType type, String source, String destination,
            double amount, double fee, double totalAmount,
            String currency, String description,
            String referenceNumber, String initiatedBy) {
        Transaction transaction = new Transaction();
        transaction.transactionType = type;
        transaction.sourceAccountNumber = source;
        transaction.destinationAccountNumber = destination;
        transaction.amount = amount;
        transaction.fee = fee;
        transaction.totalAmount = totalAmount;
        transaction.currency = currency;
        transaction.status = TransactionStatus.PENDING;
        transaction.description = description;
        transaction.referenceNumber = referenceNumber;
        transaction.initiatedBy = initiatedBy;
        transactionRepository.persist(transaction);
        return transaction;
    }

    private void validateAccountActive(String accountNumber) {
        try {
            AccountValidationResponse validation = accountServiceClient.validateAccount(accountNumber);
            if (!validation.valid) {
                throw new AccountServiceException("Account is not active: " + accountNumber);
            }
        } catch (AccountServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new AccountServiceException("Account not found: " + accountNumber);
        }
    }

    private void validateSufficientFunds(String accountNumber, double amount) {
        FundsValidationResponse validation = accountServiceClient.validateFunds(
                new ValidateFundsRequest(accountNumber, amount));
        if (!validation.valid) {
            throw new InsufficientFundsException(
                    "Insufficient funds. Available: " + validation.availableBalance
                            + ", Required: " + amount);
        }
    }

    private void failTransaction(Transaction transaction, String errorMessage) {
        transaction.status = TransactionStatus.FAILED;
        transaction.errorMessage = errorMessage;
        transaction.completedAt = LocalDateTime.now();
        transactionRepository.persist(transaction);
    }
}
