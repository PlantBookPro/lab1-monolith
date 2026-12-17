package com.plantarena.tournaments.application;

import com.plantarena.shared.transaction.TransactionExecutor;
import com.plantarena.tournaments.application.gateway.PlantEligibilityGateway;
import java.util.UUID;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/** Owns the local transaction so compensation also observes commit failures. */
@Slf4j
public final class PlantReservationTransaction {

    private final PlantEligibilityGateway eligibility;
    private UUID reservationId;

    private PlantReservationTransaction(PlantEligibilityGateway eligibility) {
        this.eligibility = eligibility;
    }

    public static <T> T execute(TransactionExecutor tx, PlantEligibilityGateway eligibility,
                                Function<PlantReservationTransaction, T> action) {
        if (tx.isActualTransactionActive()) {
            throw new IllegalStateException("Reservation transaction must own its commit boundary");
        }
        var reservation = new PlantReservationTransaction(eligibility);
        try {
            return tx.execute(() -> action.apply(reservation));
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

    public UUID reserve(UUID ownerId, UUID plantId, UUID idempotencyKey) {
        if (reservationId != null) {
            throw new IllegalStateException("Only one reservation per submission is supported");
        }
        reservationId = eligibility.reserve(ownerId, plantId, idempotencyKey);
        return reservationId;
    }
}
