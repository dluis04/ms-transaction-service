package com.challengebank.transaction.health;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

@Readiness
@ApplicationScoped
public class DatabaseHealthCheck implements HealthCheck {

    @Inject
    EntityManager entityManager;

    @Override
    public HealthCheckResponse call() {
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            return HealthCheckResponse.named("transaction-database")
                    .withData("database", "PostgreSQL")
                    .withData("status", "connected")
                    .up()
                    .build();
        } catch (Exception e) {
            Log.errorf("Database health check failed: %s", e.getMessage());
            return HealthCheckResponse.named("transaction-database")
                    .withData("database", "PostgreSQL")
                    .withData("error", e.getMessage())
                    .down()
                    .build();
        }
    }
}
