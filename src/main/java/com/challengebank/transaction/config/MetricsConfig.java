package com.challengebank.transaction.config;

import com.challengebank.transaction.model.enums.TransactionStatus;
import com.challengebank.transaction.repository.TransactionRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class MetricsConfig {

    @Inject
    MeterRegistry meterRegistry;

    @Inject
    TransactionRepository transactionRepository;

    void onStart(@Observes StartupEvent ev) {
        Gauge.builder("transaction.completed.total",
                        transactionRepository,
                        repo -> repo.countByStatus(TransactionStatus.COMPLETED))
                .description("Total number of completed transactions")
                .register(meterRegistry);

        Gauge.builder("transaction.failed.total",
                        transactionRepository,
                        repo -> repo.countByStatus(TransactionStatus.FAILED))
                .description("Total number of failed transactions")
                .register(meterRegistry);

        Gauge.builder("transaction.pending.total",
                        transactionRepository,
                        repo -> repo.countByStatus(TransactionStatus.PENDING))
                .description("Total number of pending transactions")
                .register(meterRegistry);
    }
}
