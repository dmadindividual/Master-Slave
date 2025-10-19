package topg.master_slave.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import topg.master_slave.config.ReplicationProperties;
import topg.master_slave.entity.User;
import topg.master_slave.enums.ReplicationMode;
import topg.master_slave.reposiitory.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ReplicationProperties replicationProps;
    private final  ReplicationVerifier replicationVerifier;


    /**
     * ASYNCHRONOUS WRITE
     * - Writes to master and returns immediately
     * - Slaves replicate in background
     * - Fast but may have replication lag
     */
    @Transactional
    public User createUserAsync(String name, String email) {
        System.out.println("\n📝 [ASYNC MODE] Writing to MASTER...");
        User user = new User(name, email);
        User saved = userRepository.save(user);

        System.out.println("✅ [ASYNC MODE] Write completed immediately (ID: " + saved.getId() + ")");
        System.out.println("⏳ [ASYNC MODE] Slaves will replicate in background");

        return saved;
    }

    /**
     * SYNCHRONOUS WRITE
     * - Writes to master
     * - Waits for slaves to replicate
     * - Slower but ensures consistency
     */
    @Transactional
    public User createUserSync(String name, String email) {
        System.out.println("\n📝 [SYNC MODE] Writing to MASTER...");
        User user = new User(name, email);
        User saved = userRepository.save(user);

        System.out.println("✅ [SYNC MODE] Master write completed (ID: " + saved.getId() + ")");

        // Wait for replication to complete
        boolean replicated = replicationVerifier.waitForSyncReplication(
                saved.getId(),
                replicationProps.getSyncTimeoutMs()
        );

        if (!replicated) {
            throw new RuntimeException("Replication timeout - data may not be on slaves yet");
        }

        return saved;
    }

    /**
     * Smart write - uses configured mode
     */
    @Transactional
    public User createUser(String name, String email) {
        if (replicationProps.getMode() == ReplicationMode.SYNC) {
            return createUserSync(name, email);
        } else {
            return createUserAsync(name, email);
        }
    }

    /**
     * UPDATE operations
     */
    @Transactional
    public User updateUserAsync(Long id, String newEmail) {
        System.out.println("\n📝 [ASYNC MODE] Updating on MASTER...");
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setEmail(newEmail);
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    @Transactional
    public User updateUserSync(Long id, String newEmail) {
        System.out.println("\n📝 [SYNC MODE] Updating on MASTER...");
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setEmail(newEmail);
        user.setUpdatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);

        replicationVerifier.waitForSyncReplication(saved.getId(), replicationProps.getSyncTimeoutMs());
        return saved;
    }

    /**
     * READ operations - always from SLAVE
     */
    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long id) {
        System.out.println("\n📖 Reading from SLAVE (round-robin)");
        return userRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        System.out.println("\n📖 Reading all users from SLAVE");
        return userRepository.findAll();
    }

    /**
     * READ with replication wait (for ASYNC mode)
     * Useful when you need fresh data after write
     */
    @Transactional(readOnly = true)
    public Optional<User> getUserByIdWithWait(Long id) {
        // In async mode, wait a bit for replication
        if (replicationProps.getMode() == ReplicationMode.ASYNC) {
            try {
                System.out.println("⏳ [ASYNC MODE] Waiting " +
                        replicationProps.getWaitForReplicationMs() + "ms for replication...");
                Thread.sleep(replicationProps.getWaitForReplicationMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("📖 Reading from SLAVE");
        return userRepository.findById(id);
    }
}

