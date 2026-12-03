package com.plantarena.tournaments.application;

import com.plantarena.tournaments.application.port.out.PlantEligibilityGateway;
import java.util.UUID;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Owns the local transaction so compensation also observes commit failures. */
@Slf4j
final class PlantReservationTransaction {

    private final PlantEligibilityGateway eligibility;
    private UUID reservationId;

    private PlantReservationTransaction(PlantEligibilityGateway eligibility) {
        this.eligibility = eligibility;
    }

    static <T> T execute(TransactionTemplate transactions, PlantEligibilityGateway eligibility,
                         Function<PlantReservationTransaction, T> action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Reservation transaction must own its commit boundary");
        }
        var reservation = new PlantReservationTransaction(eligibility);
        try {
            return transactions.execute(status -> action.apply(reservation));
        } catch (RuntimeException failure) {
            if (reservation.reservationId != null) {
                try {
                    eligibility.release(reservation.reservationId);
                } catch (RuntimeException compensationFailure) {
                    failure.addSuppressed(compensationFailure);
                    log.error("Не удалось освободить резерв {} после отката заявки",
                        reservation.reservationId, compensationFailure);
                }
            }
            throw failure;
        }
    }

    UUID reserve(UUID ownerId, UUID plantId, UUID idempotencyKey) {
        if (reservationId != null) {
            throw new IllegalStateException("Only one reservation per submission is supported");
        }
        reservationId = eligibility.reserve(ownerId, plantId, idempotencyKey);
        return reservationId;
    }
}
