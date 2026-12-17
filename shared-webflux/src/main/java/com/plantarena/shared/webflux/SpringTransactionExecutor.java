package com.plantarena.shared.webflux;

import com.plantarena.shared.transaction.TransactionExecutor;
import java.util.function.Supplier;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

public class SpringTransactionExecutor implements TransactionExecutor {

    private final TransactionTemplate writeTemplate;
    private final TransactionTemplate readOnlyTemplate;

    public SpringTransactionExecutor(PlatformTransactionManager transactionManager) {
        this.writeTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTemplate.setReadOnly(true);
    }

    @Override
    public <T> T execute(Supplier<T> action) {
        return writeTemplate.execute(status -> action.get());
    }

    @Override
    public <T> T executeReadOnly(Supplier<T> action) {
        return readOnlyTemplate.execute(status -> action.get());
    }

    @Override
    public boolean isActualTransactionActive() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }
}
