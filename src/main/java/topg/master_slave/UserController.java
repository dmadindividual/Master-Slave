package topg.master_slave;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import topg.master_slave.entity.User;
import topg.master_slave.service.ReplicationVerifier;
import topg.master_slave.service.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final ReplicationVerifier replicationVerifier;



    @PostMapping("/async")
    public ResponseEntity<User> createUserAsync(@RequestBody CreateUserRequest request) {
        User user = userService.createUserAsync(request.name, request.email);
        return ResponseEntity.ok(user);
    }

    @PostMapping("/sync")
    public ResponseEntity<User> createUserSync(@RequestBody CreateUserRequest request) {
        User user = userService.createUserSync(request.name, request.email);
        return ResponseEntity.ok(user);
    }

    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody CreateUserRequest request) {
        User user = userService.createUser(request.name, request.email);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/wait")
    public ResponseEntity<User> getUserWithWait(@PathVariable Long id) {
        return userService.getUserByIdWithWait(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/replication/status")
    public ResponseEntity<ReplicationVerifier.ReplicationStatus> getReplicationStatus() {
        return ResponseEntity.ok(replicationVerifier.getReplicationStatus());
    }

    static class CreateUserRequest {
        public String name;
        public String email;
    }
}