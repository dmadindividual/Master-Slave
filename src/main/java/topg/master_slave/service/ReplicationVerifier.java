package topg.master_slave.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
public class ReplicationVerifier {

    private final JdbcTemplate masterTemplate;
    private final JdbcTemplate slave1Template;
    private final JdbcTemplate slave2Template;

    public ReplicationVerifier(
            @Qualifier("masterDataSource") DataSource master,
            @Qualifier("slave1DataSource") DataSource slave1,
            @Qualifier("slave2DataSource") DataSource slave2) {
        this.masterTemplate = new JdbcTemplate(master);
        this.slave1Template = new JdbcTemplate(slave1);
        this.slave2Template = new JdbcTemplate(slave2);
    }

    /**
     * SYNCHRONOUS REPLICATION VERIFICATION
     * Waits until data appears on slaves or timeout
     */
    public boolean waitForSyncReplication(Long userId, long timeoutMs) {
        long startTime = System.currentTimeMillis();

        System.out.println("🔄 [SYNC MODE] Waiting for replication to complete...");

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            boolean onSlave1 = checkUserExists(slave1Template, userId);
            boolean onSlave2 = checkUserExists(slave2Template, userId);

            if (onSlave1 && onSlave2) {
                long elapsed = System.currentTimeMillis() - startTime;
                System.out.println("✅ [SYNC MODE] Replication complete in " + elapsed + "ms");
                return true;
            }

            try {
                Thread.sleep(10); // Check every 10ms
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        System.out.println("⚠️ [SYNC MODE] Replication timeout after " + timeoutMs + "ms");
        return false;
    }

    /**
     * Check replication lag between master and slaves
     */
    public ReplicationStatus getReplicationStatus() {
        try {
            // Get master position
            String masterStatus = masterTemplate.queryForObject(
                    "SHOW MASTER STATUS",
                    (rs, rowNum) -> rs.getString("File") + ":" + rs.getLong("Position")
            );

            // Get slave1 position
            Long slave1Lag = slave1Template.queryForObject(
                    "SHOW SLAVE STATUS",
                    (rs, rowNum) -> rs.getLong("Seconds_Behind_Master")
            );

            // Get slave2 position
            Long slave2Lag = slave2Template.queryForObject(
                    "SHOW SLAVE STATUS",
                    (rs, rowNum) -> rs.getLong("Seconds_Behind_Master")
            );

            return new ReplicationStatus(masterStatus, slave1Lag, slave2Lag);

        } catch (Exception e) {
            System.err.println("Could not get replication status: " + e.getMessage());
            return new ReplicationStatus("unknown", null, null);
        }
    }

    private boolean checkUserExists(JdbcTemplate template, Long userId) {
        try {
            Integer count = template.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE id = ?",
                    Integer.class,
                    userId
            );
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // Inner class for replication status
    public static class ReplicationStatus {
        public String masterPosition;
        public Long slave1Lag;
        public Long slave2Lag;

        public ReplicationStatus(String masterPosition, Long slave1Lag, Long slave2Lag) {
            this.masterPosition = masterPosition;
            this.slave1Lag = slave1Lag;
            this.slave2Lag = slave2Lag;
        }

        @Override
        public String toString() {
            return String.format("Master: %s, Slave1 Lag: %ds, Slave2 Lag: %ds",
                    masterPosition, slave1Lag != null ? slave1Lag : -1, slave2Lag != null ? slave2Lag : -1);
        }
    }
}