package topg.master_slave.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import topg.master_slave.enums.ReplicationMode;

@Configuration
@ConfigurationProperties(prefix = "replication")
public class ReplicationProperties {
    private ReplicationMode mode = ReplicationMode.ASYNC;
    private int waitForReplicationMs = 100;
    private int syncTimeoutMs = 5000;

    public ReplicationMode getMode() { return mode; }
    public void setMode(ReplicationMode mode) { this.mode = mode; }

    public int getWaitForReplicationMs() { return waitForReplicationMs; }
    public void setWaitForReplicationMs(int ms) { this.waitForReplicationMs = ms; }

    public int getSyncTimeoutMs() { return syncTimeoutMs; }
    public void setSyncTimeoutMs(int ms) { this.syncTimeoutMs = ms; }
}
