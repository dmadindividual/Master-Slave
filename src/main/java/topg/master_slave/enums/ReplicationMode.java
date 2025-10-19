package topg.master_slave.enums;

public enum ReplicationMode {
    ASYNC,  // Master writes immediately, slaves replicate later (faster)
    SYNC    // Master waits for slave confirmation (slower, more consistent)
}