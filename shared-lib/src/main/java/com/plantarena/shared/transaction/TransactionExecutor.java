package com.plantarena.shared.transaction;

import java.util.function.Supplier;

public interface TransactionExecutor {

    <T> T execute(Supplier<T> action);

    <T> T executeReadOnly(Supplier<T> action);

    default void run(Runnable action) {
        execute(() -> {
            action.run();
            return null;
        });
    }

    default void runReadOnly(Runnable action) {
        executeReadOnly(() -> {
            action.run();
            return null;
        });
    }

    default boolean isActualTransactionActive() {
        return false;
    }

    static TransactionExecutor direct() {
        return new TransactionExecutor() {
            @Override
            public <T> T execute(Supplier<T> action) {
                return action.get();
            }

            @Override
            public <T> T executeReadOnly(Supplier<T> action) {
                return action.get();
            }
        };
    }
}
