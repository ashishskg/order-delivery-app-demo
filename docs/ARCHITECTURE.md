# Microservices Architecture Overview

Complete explanation of project structure, service communication, API Gateway, and security configuration.

---

## 📁 Project Structure

```
microservice-apps/
├── services/                          # All microservices (Maven modules)
│   ├── api-gateway/                  # Port 8080 - Entry point, routing
│   ├── config-server/                # Port 8888 - Centralized config
│   ├── eureka-server/                # Port 8761 - Service discovery
│   ├── auth-service/                 # Port 8081 - Authentication & JWT
│   ├── user-service/                 # Port 8082 - User profiles
│   ├── order-service/                # Port 8083 - Order management
│   ├── product-service/              # Port 8084 - Product catalog
│   ├── payment-service/              # Port 8085 - Payment processing
│   └── notification-service/         # Port 8086 - Notifications (Kafka consumer)
├── infrastructure/                    # Terraform for AWS (VPC, EKS, RDS, ECR)
├── k8s/                              # Kubernetes manifests
├── docker/                           # Docker init scripts
├── docs/                             # Documentation
└── pom.xml                           # Parent POM (Spring Boot 3.2.5, Java 21)
```

**Technology Stack:**
- **Spring Boot 3.2.5** (Java 21)
- **Spring Cloud 2023.0.1** (Gateway, Eureka, Config)
- **Spring Cloud Gateway** (Reactive, non-blocking)
- **Netflix Eureka** (Service discovery)
- **Apache Kafka** (Event-driven communication)
- **MySQL 8.0** (Per-service databases)
- **Flyway** (Database migrations)
- **JWT** (JSON Web Tokens for auth)

---

## 🔄 Service Communication Patterns

### 1. **Synchronous (HTTP/REST) via API Gateway**

```
Client → API Gateway (8080) → Eureka → Backend Service
```

**Flow:**
1. Client sends request to **API Gateway** (`http://localhost:8080`)
2. Gateway uses **Eureka** to discover backend service instances
3. Gateway routes using **Spring Cloud LoadBalancer** (`lb://service-name`)
4. Request forwarded to backend service
5. Response returned to client

**Example:**
```bash
# Client request
GET http://localhost:8080/api/v1/products

# Gateway routes to:
lb://product-service → Eureka resolves → http://192.168.1.100:8084/api/v1/products
```

### 2. **Asynchronous (Event-Driven) via Kafka**

```
Producer Service → Kafka Topic → Consumer Service(s)
```

**Topics:**
- `user.events` - User registration, updates
- `order.events` - Order created, updated, cancelled
- `payment.events` - Payment created, completed, failed
- `product.events` - Product updates

**Example Flow:**
```
1. auth-service: User registers
   ↓ publishes event
2. Kafka Topic: "user.events" (key: userId, value: JSON)
   ↓ consumed by
3. user-service: Creates profile automatically
```

**Event Format:**
```json
{
  "eventId": "uuid",
  "eventType": "user.registered",
  "timestamp": 1234567890,
  "aggregateId": "user-uuid",
  "payload": { "userId": "...", "email": "..." }
}
```

---

## 🚪 API Gateway Configuration

### **Spring Cloud Gateway** (Reactive, Non-Blocking)

**Location:** `services/api-gateway/src/main/resources/application.yml`

**Key Features:**
1. **Service Discovery Integration**
   ```yaml
   spring.cloud.gateway.discovery.locator.enabled: true
   spring.cloud.gateway.discovery.locator.lower-case-service-id: true
   ```
   - Automatically discovers services from Eureka
   - Routes can use `lb://service-name` (load-balanced)

2. **Static Routes** (Explicit path-based routing)
   ```yaml
   routes:
     - id: auth-service
       uri: lb://auth-service          # Load-balanced via Eureka
       predicates:
         - Path=/auth/**
     - id: user-service
       uri: lb://user-service
       predicates:
         - Path=/api/v1/users/**
   ```

3. **Load Balancing**
   - Uses **Spring Cloud LoadBalancer** (default)
   - Automatically distributes requests across multiple instances
   - Health checks via Eureka

**Current Routes:**
| Path Pattern | Service | Port |
|--------------|---------|------|
| `/auth/**` | auth-service | 8081 |
| `/api/v1/users/**` | user-service | 8082 |
| `/api/v1/orders/**` | order-service | 8083 |
| `/api/v1/products/**` | product-service | 8084 |
| `/api/v1/payments/**` | payment-service | 8085 |
| `/api/v1/notifications/**` | notification-service | 8086 |

**Note:** Currently **no JWT validation** at gateway level. Each backend service handles its own security (or relies on `X-User-Id` header for user context).

---

## 🔐 Security Configuration

### **JWT Issuer: Auth Service**

**Location:** `services/auth-service/src/main/java/com/example/auth/service/JwtService.java`

**JWT Configuration:**
```java
// JWT Properties (application.yml or JwtProperties bean)
app.jwt.secret: "default-secret-change-in-production-use-secrets-manager"
app.jwt.accessTokenValiditySeconds: 900        // 15 minutes
app.jwt.refreshTokenValiditySeconds: 604800   // 7 days
```

**JWT Token Structure:**
```json
{
  "sub": "user-uuid",           // Subject (userId)
  "email": "user@example.com",
  "roles": ["USER"],
  "iat": 1234567890,            // Issued at
  "exp": 1234568790             // Expiration
}
```

**Algorithm:** `HS384` (HMAC SHA-384)
- Secret key derived from `app.jwt.secret`
- Signed with `io.jsonwebtoken:jjwt`

**Token Creation:**
```java
// In AuthService.login()
String accessToken = jwtService.createAccessToken(
    user.getId(),      // userId (UUID)
    user.getEmail(),
    roles              // ["USER"]
);
```

### **Spring Security in Auth Service**

**Location:** `services/auth-service/src/main/java/com/example/auth/config/SecurityConfig.java`

**Current Configuration:**
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

**Status:** 
- ✅ **CSRF disabled** (stateless API)
- ✅ **All endpoints permitAll()** (no authentication required at Spring Security level)
- ✅ **BCrypt password encoding** for stored passwords
- ⚠️ **No JWT validation** in auth-service (it issues tokens, doesn't validate them)

**Why?** Auth service is the **token issuer**. Other services (or gateway) should validate tokens, not the issuer itself.

### **Security Flow:**

```
1. Client → POST /auth/login
   ↓
2. Auth Service validates credentials (email/password)
   ↓
3. Auth Service generates JWT (signed with secret)
   ↓
4. Returns: { userId, accessToken, refreshToken }
   ↓
5. Client uses accessToken in Authorization header
   ↓
6. Backend services validate JWT (or use X-User-Id header)
```

**Current Implementation:**
- **Auth service:** Issues JWT tokens ✅
- **Other services:** Use `X-User-Id` header (not JWT validation yet) ⚠️
- **API Gateway:** No JWT validation (passes through) ⚠️

**Recommended Enhancement:**
Add JWT validation filter at API Gateway level to:
- Validate token signature
- Extract `userId` from `sub` claim
- Forward `X-User-Id` header to backend services
- Reject invalid/expired tokens

---

## 🗄️ Database Architecture

### **Database-per-Service Pattern**

Each service has its own MySQL database:

| Service | Database | User | Port (Docker) |
|---------|----------|------|--------------|
| auth-service | `auth_db` | `auth/auth` | 53306 |
| user-service | `user_db` | `user/user` | 53306 |
| order-service | `order_db` | `order/order` | 53306 |
| product-service | `product_db` | `product/product` | 53306 |
| payment-service | `payment_db` | `payment/payment` | 53306 |
| notification-service | `notification_db` | `notification/notification` | 53306 |

**Schema Management:**
- **Flyway** migrations in `src/main/resources/db/migration/`
- Each service manages its own schema independently
- Migrations run automatically on startup

---

## 🔍 Service Discovery (Eureka)

### **Eureka Server**

**Location:** `services/eureka-server/`
**Port:** `8761`
**Dashboard:** `http://localhost:8761`

**Configuration:**
```yaml
eureka:
  instance:
    hostname: localhost
  client:
    register-with-eureka: false    # Server doesn't register itself
    fetch-registry: false           # Server doesn't fetch registry
```

### **Eureka Clients (All Services)**

**Configuration (same for all services):**
```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    prefer-ip-address: true         # Use IP instead of hostname
```

**Service Registration:**
- Each service registers with Eureka on startup
- Heartbeat every 30 seconds
- Service name: `AUTH-SERVICE`, `USER-SERVICE`, etc. (uppercase)
- Gateway uses lowercase: `lb://auth-service` (auto-converted)

---

## ⚙️ Configuration Server

### **Spring Cloud Config Server**

**Location:** `services/config-server/`
**Port:** `8888`
**Profile:** `native` (classpath-based, no Git)

**Configuration:**
```yaml
spring:
  profiles:
    active: native
  cloud:
    config:
      server:
        native:
          search-locations: classpath:/config
```

**Config Files:**
- `src/main/resources/config/application.yml` - Shared config for all services

**Client Configuration:**
```yaml
spring:
  config:
    import: optional:configserver:${CONFIG_SERVER_URI:http://localhost:8888}
```

**Note:** `optional:` prefix means services can start even if config-server is down (falls back to local `application.yml`).

---

## 📡 Event-Driven Communication (Kafka)

### **Infrastructure**

**Docker Compose:**
- **Zookeeper:** Port `2181`
- **Kafka:** Port `9092`
- **Auto-create topics:** Enabled

### **Event Producers**

**auth-service:**
- Publishes `user.registered` → Topic: `user.events`

**order-service:**
- Publishes `order.created`, `order.updated` → Topic: `order.events`

**payment-service:**
- Publishes `payment.created`, `payment.completed`, `payment.failed` → Topic: `payment.events`

**product-service:**
- Publishes `product.updated` → Topic: `product.events`

### **Event Consumers**

**user-service:**
- Consumes `user.registered` → Creates profile automatically

**notification-service:**
- Consumes all events → Sends notifications (email/SMS)

**Event Format:**
```json
{
  "eventId": "uuid",
  "eventType": "user.registered",
  "timestamp": 1234567890,
  "aggregateId": "user-uuid",
  "payload": { ... }
}
```

**Kafka Key:** Usually `aggregateId` (userId, orderId, etc.) for partitioning

---

## 🚀 Startup Order

1. **Infrastructure** (Docker Compose)
   ```bash
   docker-compose up -d  # MySQL, Kafka, Zookeeper
   ```

2. **Eureka Server** (Port 8761)
   ```bash
   mvn -f services/eureka-server/pom.xml spring-boot:run
   ```

3. **Config Server** (Port 8888) - Optional
   ```bash
   mvn -f services/config-server/pom.xml spring-boot:run
   ```

4. **Backend Services** (with `MYSQL_PORT=53306`)
   ```bash
   MYSQL_PORT=53306 mvn -f services/auth-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/user-service/pom.xml spring-boot:run
   # ... etc
   ```

5. **API Gateway** (Port 8080) - Last
   ```bash
   mvn -f services/api-gateway/pom.xml spring-boot:run
   ```

**Why this order?**
- Eureka must be up first (services register on startup)
- Backend services register with Eureka
- Gateway starts last (needs services to be registered)

---

## 🔗 Complete Request Flow Example

### **Scenario: User creates an order**

```
1. Client → POST http://localhost:8080/api/v1/orders
   Headers: X-User-Id: user-uuid
   Body: { "items": [...] }

2. API Gateway (8080)
   ├─ Matches route: Path=/api/v1/orders/**
   ├─ Resolves: lb://order-service via Eureka
   └─ Forwards to: http://192.168.1.100:8083/api/v1/orders

3. Order Service (8083)
   ├─ Validates X-User-Id header
   ├─ Creates order in order_db
   ├─ Publishes event: order.created → Kafka topic "order.events"
   └─ Returns: OrderResponse

4. Kafka Topic: "order.events"
   ├─ Consumer: notification-service → Sends order confirmation
   └─ Consumer: payment-service → (if needed)

5. Response flows back: Order Service → Gateway → Client
```

---

## 📊 Service Ports Summary

| Service | Port | Purpose |
|---------|------|---------|
| API Gateway | 8080 | Entry point, routing |
| Auth Service | 8081 | Authentication, JWT issuer |
| User Service | 8082 | User profiles |
| Order Service | 8083 | Order management |
| Product Service | 8084 | Product catalog |
| Payment Service | 8085 | Payment processing |
| Notification Service | 8086 | Notifications |
| Eureka Server | 8761 | Service discovery |
| Config Server | 8888 | Configuration |
| MySQL | 53306 | Database (host port) |
| Kafka | 9092 | Event bus |

---

## 🔒 Security Summary

**Current State:**
- ✅ **JWT Issuer:** Auth service (HS384, 15min access, 7day refresh)
- ✅ **Password Encoding:** BCrypt
- ⚠️ **JWT Validation:** Not implemented at gateway (recommended)
- ⚠️ **Authorization:** Services use `X-User-Id` header (trust-based)

**Recommended Enhancements:**
1. Add JWT validation filter at API Gateway
2. Extract `userId` from JWT `sub` claim
3. Forward `X-User-Id` to backend services
4. Add role-based authorization (RBAC) using JWT `roles` claim
5. Use AWS Secrets Manager for JWT secret in production

---

## 📚 Key Files Reference

| Component | File Path |
|-----------|-----------|
| API Gateway Routes | `services/api-gateway/src/main/resources/application.yml` |
| JWT Service | `services/auth-service/src/main/java/com/example/auth/service/JwtService.java` |
| Security Config | `services/auth-service/src/main/java/com/example/auth/config/SecurityConfig.java` |
| JWT Properties | `services/auth-service/src/main/java/com/example/auth/config/JwtProperties.java` |
| Eureka Config | `services/eureka-server/src/main/resources/application.yml` |
| Kafka Producer | `services/auth-service/src/main/java/com/example/auth/event/UserRegisteredProducer.java` |
| Kafka Consumer | `services/user-service/src/main/java/com/example/user/event/UserEventConsumer.java` |
| Docker Compose | `docker-compose.yml` |
| Database Init | `docker/mysql-init/01-databases-and-users.sql` |

---

This architecture follows **microservices best practices**: service discovery, API gateway, event-driven communication, database-per-service, and centralized configuration.
