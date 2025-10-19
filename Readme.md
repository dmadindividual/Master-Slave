# MySQL Master/Slave Replication with Spring Boot

A production-ready implementation of MySQL master/slave replication architecture with Spring Boot, demonstrating both asynchronous and synchronous replication patterns commonly used in fintech and high-traffic applications.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Why Master/Slave Replication?](#why-masterslave-replication)
- [Project Structure](#project-structure)
- [Setup Instructions](#setup-instructions)
- [API Endpoints](#api-endpoints)
- [Async vs Sync Replication](#async-vs-sync-replication)
- [Testing Guide](#testing-guide)
- [Known Issues & Fixes](#known-issues--fixes)
- [Production Considerations](#production-considerations)
- [Troubleshooting](#troubleshooting)

---

## 🎯 Overview

This project demonstrates a **scalable database architecture** where:
- **1 Master Database** handles all write operations (INSERT, UPDATE, DELETE)
- **2 Slave Databases** handle all read operations (SELECT queries)
- Data automatically replicates from master to slaves
- Round-robin load balancing distributes reads across slaves
- Supports both **async** (fast) and **sync** (consistent) write modes

### Key Features

✅ Automatic read/write routing  
✅ Connection pooling with HikariCP  
✅ Round-robin load balancing  
✅ Asynchronous replication (production-ready)  
✅ Synchronous replication verification (advanced)  
✅ Docker Compose for easy setup  
✅ RESTful API with comprehensive examples  
✅ Real-time replication monitoring

---

## 🏗 Architecture

### High-Level Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                   │
│                                                               │
│  ┌───────────────┐         ┌──────────────────────┐         │
│  │  Controllers  │────────▶│  ReplicationRouting  │         │
│  └───────────────┘         │     DataSource       │         │
│         │                  └──────────┬───────────┘         │
│         │                             │                     │
│         ▼                             │                     │
│  ┌───────────────┐                   │                     │
│  │   Services    │                   │                     │
│  │  @Transactional│                  │                     │
│  │  readOnly=true/false│              │                     │
│  └───────────────┘                   │                     │
└──────────────────────────────────────┼─────────────────────┘
                                       │
                    ┌──────────────────┼──────────────────┐
                    │                  │                  │
                    ▼                  ▼                  ▼
        ┌──────────────────┐  ┌──────────────┐  ┌──────────────┐
        │  Master (3309)   │  │ Slave1 (3307)│  │ Slave2 (3308)│
        │                  │  │              │  │              │
        │  ┌────────────┐  │  │┌────────────┐│  │┌────────────┐│
        │  │   WRITES   │  │  ││   READS    ││  ││   READS    ││
        │  │ INSERT     │  │  ││  SELECT    ││  ││  SELECT    ││
        │  │ UPDATE     │  │  ││            ││  ││            ││
        │  │ DELETE     │  │  │└────────────┘│  │└────────────┘│
        │  └────────────┘  │  │              │  │              │
        │                  │  │              │  │              │
        └────────┬─────────┘  └──────▲───────┘  └──────▲───────┘
                 │                   │                 │
                 │   Replication     │                 │
                 └───────────────────┴─────────────────┘
                   (MySQL Binary Log Streaming)
```

### Data Flow

#### Write Operation (Async Mode)
```
1. Client POST /api/users/async
        ↓
2. Spring Boot routes to MASTER (port 3309)
        ↓
3. Master writes to database
        ↓
4. Return success to client immediately ⚡
        ↓
5. MySQL replicates to slaves in background (50-200ms)
        ↓
6. Slaves eventually have the data
```

#### Write Operation (Sync Mode)
```
1. Client POST /api/users/sync
        ↓
2. Spring Boot routes to MASTER (port 3309)
        ↓
3. Master writes to database
        ↓
4. Wait and verify data on BOTH slaves 🕐
        ↓
5. Return success only after confirmation ✓
        ↓
(Slower but guaranteed consistency)
```

#### Read Operation
```
1. Client GET /api/users
        ↓
2. Spring Boot routes to SLAVE (round-robin)
        ↓
3. Request 1 → Slave1 (port 3307)
   Request 2 → Slave2 (port 3308)
   Request 3 → Slave1 (port 3307)
   Request 4 → Slave2 (port 3308)
        ↓
4. Return data to client
```

---

## 🤔 Why Master/Slave Replication?

### The Problem

Imagine you have a popular application:
- **1 million users** checking their profiles (READ operations)
- **10,000 users** updating their data per minute (WRITE operations)

If you use **one database** for everything:
- Database becomes overloaded 🔥
- Slow response times 🐌
- Potential downtime 💥

### The Solution: Master/Slave Replication

**Separate reads and writes:**
- Master handles 10,000 writes/min (manageable)
- Slaves handle 1 million reads/min (distributed across 2+ servers)

### Real-World Use Cases

| Industry | Use Case |
|----------|----------|
| **E-commerce** | Product catalog (read-heavy) vs order processing (write) |
| **Social Media** | Feed viewing (millions of reads) vs posting (fewer writes) |
| **Fintech** | Transaction history (reads) vs payments (writes) |
| **Gaming** | Leaderboards (reads) vs score updates (writes) |
| **SaaS** | Dashboard analytics (reads) vs user actions (writes) |

### Benefits

1. **Performance** 🚀
    - Distribute read load across multiple servers
    - Master focuses on writes only
    - Faster response times

2. **Scalability** 📈
    - Add more slaves as traffic grows
    - Horizontal scaling for reads
    - No code changes needed

3. **High Availability** 🛡️
    - If master fails, promote a slave
    - If a slave fails, others continue serving reads
    - Business continuity

4. **Cost Efficiency** 💰
    - Read replicas can use cheaper hardware
    - Master gets premium resources for writes
    - Optimize costs per use case

---

## 📁 Project Structure

```
master_slave/
├── docker-compose.yml              # Docker container orchestration
├── src/main/
│   ├── java/com/example/replication/
│   │   ├── MasterSlaveApplication.java
│   │   ├── config/
│   │   │   ├── DataSourceConfig.java           # Multi-datasource setup
│   │   │   ├── ReplicationRoutingDataSource.java  # Routing logic
│   │   │   ├── ReplicationMode.java
│   │   │   └── ReplicationProperties.java
│   │   ├── controller/
│   │   │   └── UserController.java             # REST API endpoints
│   │   ├── entity/
│   │   │   └── User.java                       # JPA entity
│   │   ├── repository/
│   │   │   └── UserRepository.java             # Data access
│   │   └── service/
│   │       ├── UserService.java                # Business logic
│   │       └── ReplicationVerifier.java        # Sync verification
│   └── resources/
│       └── application.properties              # Configuration
└── README.md
```

---

## 🚀 Setup Instructions

### Prerequisites

- **Docker Desktop** (for MySQL containers)
- **Java 17+** (for Spring Boot)
- **Maven** (for dependency management)
- **cURL or Postman** (for API testing)

### Step 1: Clone the Repository

```bash
git clone <your-repo-url>
cd master_slave
```

### Step 2: Start MySQL Containers

```bash
# Start all 3 MySQL instances
docker compose up -d

# Verify all are running
docker compose ps

# Should show:
# mysql-master   (healthy)
# mysql-slave1   (healthy)
# mysql-slave2   (healthy)
```

### Step 3: Configure Master

```bash
# Connect to master
docker exec -it mysql-master mysql -uroot -ppassword

# Run these SQL commands:
USE master_slave;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL,
    INDEX idx_name (name),
    INDEX idx_email (email)
);

CREATE USER 'replicator'@'%' IDENTIFIED WITH mysql_native_password BY 'replicator_password';
GRANT REPLICATION SLAVE ON *.* TO 'replicator'@'%';
FLUSH PRIVILEGES;

SHOW MASTER STATUS;
-- Note the File and Position values!

EXIT;
```

### Step 4: Configure Slaves

**For Slave1:**

```bash
docker exec -it mysql-slave1 mysql -uroot -ppassword

USE master_slave;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL,
    INDEX idx_name (name),
    INDEX idx_email (email)
);

STOP REPLICA;
RESET REPLICA;

CHANGE REPLICATION SOURCE TO
  SOURCE_HOST='mysql-master',
  SOURCE_USER='replicator',
  SOURCE_PASSWORD='replicator_password',
  SOURCE_LOG_FILE='mysql-bin.000004',  -- FROM MASTER STATUS
  SOURCE_LOG_POS=574;                   -- FROM MASTER STATUS

START REPLICA;
SHOW REPLICA STATUS\G
-- Verify: Replica_IO_Running: Yes, Replica_SQL_Running: Yes

EXIT;
```

**Repeat for Slave2** (same commands)

### Step 5: Run Spring Boot Application

```bash
mvn clean install
mvn spring-boot:run
```

Application starts on **http://localhost:8080**

### Step 6: Verify Setup

```bash
# Test async write
curl -X POST http://localhost:8080/api/users/async \
  -H "Content-Type: application/json" \
  -d '{"name":"Test User","email":"test@example.com"}'

# Check if replicated
sleep 1
curl http://localhost:8080/api/users

# Should see the user!
```

---

## 🔌 API Endpoints

### 1. Create User (Async) - RECOMMENDED ✅

```http
POST /api/users/async
Content-Type: application/json

{
  "name": "Alice",
  "email": "alice@example.com"
}
```

**Response:**
```json
{
  "id": 1,
  "name": "Alice",
  "email": "alice@example.com",
  "createdAt": "2024-10-18T10:00:00",
  "updatedAt": null
}
```

**When to use:**
- Most use cases
- High-traffic scenarios
- Non-critical data
- Acceptable eventual consistency

---

### 2. Create User (Sync) - ADVANCED ⚠️

```http
POST /api/users/sync
Content-Type: application/json

{
  "name": "Bob",
  "email": "bob@example.com"
}
```

**Response:**
```json
{
  "id": 2,
  "name": "Bob",
  "email": "bob@example.com",
  "createdAt": "2024-10-18T10:00:05",
  "updatedAt": null
}
```

**When to use:**
- Financial transactions
- Critical data (money, inventory)
- When immediate consistency is required
- Acceptable slower performance (100-500ms)

**Note:** Currently has verification issues. Use async for learning/testing.

---

### 3. Get All Users

```http
GET /api/users
```

**Response:**
```json
[
  {
    "id": 1,
    "name": "Alice",
    "email": "alice@example.com",
    "createdAt": "2024-10-18T10:00:00",
    "updatedAt": null
  }
]
```

**Routing:** Reads from slave (round-robin)

---

### 4. Get User by ID

```http
GET /api/users/{id}
```

**Example:**
```bash
curl http://localhost:8080/api/users/1
```

**Routing:** Reads from slave

---

### 5. Get User with Replication Wait

```http
GET /api/users/{id}/wait
```

**Use case:** After async write, you need to read immediately

```bash
# Create user async
curl -X POST http://localhost:8080/api/users/async \
  -H "Content-Type: application/json" \
  -d '{"name":"Quick","email":"quick@test.com"}'

# Read immediately with wait
curl http://localhost:8080/api/users/1/wait
```

---

### 6. Replication Status

```http
GET /api/users/replication/status
```

**Response:**
```json
{
  "masterPosition": "mysql-bin.000004:1452",
  "slave1Lag": 0,
  "slave2Lag": 0
}
```

**Interpretation:**
- `slave1Lag: 0` = Slave1 is fully caught up ✅
- `slave2Lag: 2` = Slave2 is 2 seconds behind ⚠️
- `null` = Unable to connect to slave ❌

---

## ⚡ Async vs Sync Replication

### Asynchronous Replication (Default) ✅

```java
@Transactional
public User createUserAsync(String name, String email) {
    User user = new User(name, email);
    return userRepository.save(user);
    // Returns immediately!
    // Slaves replicate in background (50-200ms)
}
```

**Pros:**
- ⚡ Fast (5-50ms response time)
- 📈 High throughput
- 🎯 Perfect for 95% of use cases

**Cons:**
- ⏱️ Replication lag (data may not be on slaves yet)
- 🔍 Read-after-write may return old data

**Use for:**
- Blog posts, comments
- User profile updates
- Analytics events
- Social media interactions
- Product catalog updates

---

### Synchronous Replication (Advanced) 🔒

```java
@Transactional
public User createUserSync(String name, String email) {
    User user = new User(name, email);
    User saved = userRepository.save(user);
    
    // Wait for slaves to confirm!
    replicationVerifier.waitForSyncReplication(saved.getId(), 5000);
    
    return saved;
}
```

**Pros:**
- ✅ Guaranteed consistency
- 🔒 Data confirmed on all servers
- 🎯 Perfect for critical operations

**Cons:**
- 🐌 Slower (100-500ms response time)
- 📉 Lower throughput
- ⚠️ If slave fails, write can fail

**Use for:**
- Payment processing
- Money transfers
- Account balance updates
- Inventory management
- Regulatory compliance data

---

## 🧪 Testing Guide

### Test 1: Verify Replication Works

```bash
# Insert on master
docker exec mysql-master mysql -uroot -ppassword -e \
  "INSERT INTO master_slave.users (name, email) VALUES ('Test', 'test@example.com');"

# Check all databases
docker exec mysql-master mysql -uroot -ppassword -e "SELECT * FROM master_slave.users;"
docker exec mysql-slave1 mysql -uroot -ppassword -e "SELECT * FROM master_slave.users;"
docker exec mysql-slave2 mysql -uroot -ppassword -e "SELECT * FROM master_slave.users;"

# All should show the same data!
```

---

### Test 2: Round-Robin Load Balancing

```bash
# Make 6 requests
for i in {1..6}; do
  echo "Request $i:"
  curl -s http://localhost:8080/api/users | jq length
  sleep 1
done
```

**Console should show:**
```
→ Routing to: slave1
→ Routing to: slave2
→ Routing to: slave1
→ Routing to: slave2
```

---

### Test 3: Async Performance

```bash
# Time the request
time curl -X POST http://localhost:8080/api/users/async \
  -H "Content-Type: application/json" \
  -d '{"name":"Speed Test","email":"speed@test.com"}'

# Should complete in ~10-50ms
```

---

### Test 4: Read-After-Write Problem

```bash
# Create user async
RESPONSE=$(curl -X POST http://localhost:8080/api/users/async \
  -H "Content-Type: application/json" \
  -d '{"name":"Test Lag","email":"lag@test.com"}')

ID=$(echo $RESPONSE | jq -r '.id')

# Try to read immediately (might fail due to lag)
curl http://localhost:8080/api/users/$ID

# Read with wait (should succeed)
curl http://localhost:8080/api/users/$ID/wait
```

---

## 🐛 Known Issues & Fixes

### Issue 1: Sync Mode Timeout ❌

**Problem:**
```
⚠️ [SYNC MODE] Replication timeout after 5000ms
```

**Root Cause:**  
The `ReplicationVerifier` cannot properly connect to slave datasources to verify replication completion.

**Workaround:**  
Use async mode for learning. In production, implement:
1. Event-driven verification
2. Database triggers
3. Message queues (Kafka/RabbitMQ)

**Fix Request:**  
To help fix the sync mode, run these debug commands and share the output:

```bash
# 1. Test manual replication
docker exec mysql-master mysql -uroot -ppassword -e \
  "INSERT INTO master_slave.users (name, email) VALUES ('Debug Test', 'debug@test.com');"

sleep 1

docker exec mysql-slave1 mysql -uroot -ppassword -e \
  "SELECT * FROM master_slave.users WHERE email='debug@test.com';"

docker exec mysql-slave2 mysql -uroot -ppassword -e \
  "SELECT * FROM master_slave.users WHERE email='debug@test.com';"

# 2. Check replication status
docker exec mysql-slave1 mysql -uroot -ppassword -e "SHOW REPLICA STATUS\G" | grep -E "Running|Behind"
docker exec mysql-slave2 mysql -uroot -ppassword -e "SHOW REPLICA STATUS\G" | grep -E "Running|Behind"

# 3. Check Spring Boot connection
curl http://localhost:8080/api/users/replication/status
```

**Share the output** and we can diagnose the issue!

---

### Issue 2: Replication Lag

**Symptoms:**  
Data written to master doesn't appear on slaves immediately.

**Normal Behavior:**  
Async replication has 50-200ms lag. This is expected!

**If lag > 5 seconds:**
```bash
# Check slave status
docker exec mysql-slave1 mysql -uroot -ppassword -e "SHOW REPLICA STATUS\G"

# Look for:
# Seconds_Behind_Source: X (should be 0-1)
```

---

## 🏭 Production Considerations

### 1. Connection Pooling

Already configured with HikariCP:
```properties
spring.datasource.master.hikari.maximum-pool-size=10
spring.datasource.master.hikari.minimum-idle=2
```

**Tune based on traffic:**
- Low traffic: 5-10 connections
- Medium traffic: 20-50 connections
- High traffic: 50-100 connections

---

### 2. Monitoring

**Implement:**
- Replication lag alerts (> 5 seconds)
- Slave health checks
- Master failover automation
- Query performance monitoring

**Tools:**
- Prometheus + Grafana
- AWS CloudWatch
- New Relic
- Datadog

---

### 3. Security

```properties
# Use strong passwords
spring.datasource.master.password=${DB_PASSWORD}

# Encrypt connections
spring.datasource.master.jdbc-url=jdbc:mysql://host:3306/db?useSSL=true

# Use separate read-only user for slaves
spring.datasource.slave1.username=readonly_user
```

---

### 4. Backup Strategy

- Master: Full backups + binary logs
- Slaves: Can be rebuilt from master
- Test restoration regularly

---

### 5. Scaling

**Add more slaves:**
```yaml
# docker-compose.yml
mysql-slave3:
  image: mysql:8.0
  ports:
    - "3310:3306"
  # ... same config
```

**Update Spring Boot:**
```java
// Add slave3 datasource
@Bean
public DataSource slave3DataSource() { ... }

// Update routing logic to include slave3
```

---

## 🔧 Troubleshooting

### Problem: Container won't start

```bash
# Check logs
docker compose logs mysql-master
docker compose logs mysql-slave1

# Common fix: Remove volumes and restart
docker compose down -v
docker compose up -d
```

---

### Problem: Replication not working

```bash
# Check slave status
docker exec mysql-slave1 mysql -uroot -ppassword -e "SHOW REPLICA STATUS\G"

# Look for errors in:
# Last_IO_Error: ...
# Last_SQL_Error: ...

# Common fixes:
# 1. Recreate replication user
# 2. Reset replica position
# 3. Check network connectivity
```

---

### Problem: Can't connect to database

```bash
# Test connectivity
docker exec mysql-master mysql -uroot -ppassword -e "SELECT 1"

# Check port mapping
docker compose ps

# Verify application.properties has correct ports
```

---

## 📚 Learning Resources

### Next Steps

1. ✅ **You've learned:** Basic master/slave replication
2. 📖 **Learn next:** Sharding (horizontal partitioning)
3. 🎯 **Advanced:** Multi-master replication
4. 🚀 **Pro:** Distributed databases (Cassandra, MongoDB)

### Related Concepts

- **CAP Theorem:** Consistency vs Availability trade-offs
- **ACID Transactions:** Database reliability guarantees
- **Event Sourcing:** Alternative to traditional CRUD
- **CQRS:** Command Query Responsibility Segregation

---

## 🤝 Contributing

Issues and pull requests welcome!

**To fix sync mode:**
1. Run the debug commands in "Known Issues"
2. Share the output
3. We'll diagnose together

---

## 📄 License

MIT License - Use freely for learning and production!

---

## 🎉 Conclusion

You now understand:
- ✅ Master/slave replication architecture
- ✅ When to use async vs sync
- ✅ How fintech companies scale databases
- ✅ Production-ready patterns

**Async mode works perfectly** for 95% of use cases. Sync mode verification needs debugging, but the concept is clear!

Happy coding! 🚀

---

**Questions?** Open an issue or reach out!

**Found this helpful?** Star the repo ⭐