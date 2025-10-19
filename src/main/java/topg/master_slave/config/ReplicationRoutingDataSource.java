package topg.master_slave.config;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicInteger;

public class ReplicationRoutingDataSource extends AbstractRoutingDataSource {

    private static final AtomicInteger slaveIndex = new AtomicInteger(0);

    @Override
    protected Object determineCurrentLookupKey() {
        boolean isReadOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();

        if (isReadOnly) {
            int index = slaveIndex.getAndIncrement() % 2;
            return (index == 0) ? "slave1" : "slave2";
        }
        return "master";
    }
}