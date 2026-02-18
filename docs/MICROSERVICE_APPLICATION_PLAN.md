# Microservice Application – Planned Document

## 1. Functional Requirements

- **User management**: Registration, login, profile, roles (admin/user), JWT-based auth.
- **Order/Core domain**: Create, read, update, cancel orders; order status lifecycle.
- **Product/Catalog**: CRUD products, categories, search, inventory visibility.
- **Payment**: Initiate payment, webhook/callback handling, idempotency.
- **Notification**: Email/push/SMS (event-driven from order/payment events).
- **Reporting/Analytics**: Aggregated views (orders, revenue); read from event store or reporting DB.
- **Admin**: User/product/order management, config overrides (where allowed).

---

## 2. Non-Functional Requirements

| Area              | Requirement                                                                               |
| ----------------- | ----------------------------------------------------------------------------------------- |
| **Availability**  | 99.9% uptime; multi-AZ for critical components.                                           |
| **Performance**   | P95 latency < 500ms for read APIs; < 2s for write + event publish.                        |
| **Scalability**   | Horizontal scaling per service; Kafka consumer groups; K8s HPA.                           |
| **Resilience**    | Circuit breakers, retries, timeouts, bulkheads; graceful degradation.                     |
| **Security**      | TLS everywhere, secrets in AWS Secrets Manager, OAuth2/JWT, RBAC, encryption at rest.     |
| **Observability** | Distributed tracing (e.g. OpenTelemetry), centralized logs, metrics (Prometheus), alerts. |
| **Compliance**    | Audit logs, data retention, GDPR-ready (anonymization/deletion).                          |

---

## 3. High-Level System Design

- **Flow**: Client → CloudFront → ALB → API Gateway → Service Discovery → Microservices. Services use Config Server, Kafka for events, and RDS/ElastiCache for persistence/cache.

---

## 4. Detailed System Design

- **API Gateway**: Single entry; routing, rate limiting, JWT validation, request/response transformation.
- **Service discovery**: Eureka; services register and resolve by logical name; health checks.
- **Config Server**: Centralized config (Git or AWS Parameter Store); Spring Cloud Config client per service.
- **Resilience**: Resilience4j (circuit breaker, retry, timeout, bulkhead); fallbacks and optional caching for reads.
- **Distributed tracing**: OpenTelemetry SDK; trace ID propagation (W3C); export to AWS X-Ray or Jaeger.
- **Security**: OAuth2 Resource Server + JWT; API Gateway validates token and forwards user context; secrets from AWS Secrets Manager.
- **Event-driven**: Kafka topics per domain event; producers with idempotency; consumers with at-least-once and idempotent handlers; dead-letter handling.

---

## 5. Tech Stack

| Layer             | Technology                                                                         |
| ----------------- | ---------------------------------------------------------------------------------- |
| **Runtime**       | Java 21, Spring Boot 3.2+                                                          |
| **API**           | Spring WebFlux / Web, Spring Cloud Gateway                                         |
| **Discovery**     | Spring Cloud Netflix Eureka                                                        |
| **Config**        | Spring Cloud Config Server + Git or AWS SSM Parameter Store                        |
| **Messaging**     | Apache Kafka (AWS MSK or self-managed on K8s)                                     |
| **DB**            | Amazon RDS for MySQL (multi-AZ); per-service DB or schema                          |
| **Cache**         | Amazon ElastiCache for Redis                                                       |
| **Containers**    | Docker; base image Eclipse Temurin 21                                              |
| **Orchestration** | Kubernetes (EKS)                                                                   |
| **CI/CD**         | GitHub Actions; build, test, image push (ECR), deploy to EKS                       |
| **IaC**           | Terraform or AWS CDK                                                               |
| **Observability** | OpenTelemetry, AWS X-Ray, CloudWatch Logs/Metrics, Prometheus + Grafana (optional) |

---

## 6. Databases and AWS Services

- **Primary data**: Amazon RDS for MySQL (Multi-AZ); one DB cluster with separate schemas per service.
- **Cache**: Amazon ElastiCache for Redis.
- **Message broker**: Amazon MSK (Kafka) or self-managed Kafka on EKS.
- **Secrets**: AWS Secrets Manager.
- **Config**: AWS Systems Manager Parameter Store (or Git for Spring Config Server).
- **Object storage**: S3. **DNS/CDN**: Route 53, CloudFront.

---

## 7. Database Design (Logical)

- **auth_db**: `users`, `refresh_tokens`.
- **user_db**: `profiles`, `audit_log`.
- **order_db**: `orders`, `order_items`.
- **product_db**: `products`, `categories`, `inventory`.
- **payment_db**: `payments`.
- **notification_db**: `notifications`.

Each service owns its schema; no direct cross-DB access; use events for consistency.

---

## 8. Microservice Breakdown

| Service                  | Responsibility       | Port | DB              | Events Published             | Events Consumed                                   |
| ------------------------ | -------------------- | ---- | --------------- | ---------------------------- | ------------------------------------------------- |
| **api-gateway**          | Routing, auth        | 8080 | -               | -                            | -                                                 |
| **config-server**        | Central config       | 8888 | -               | -                            | -                                                 |
| **eureka-server**        | Service discovery    | 8761 | -               | -                            | -                                                 |
| **auth-service**         | Login, JWT, refresh  | 8081 | auth_db         | user.registered              | -                                                 |
| **user-service**         | Profile CRUD         | 8082 | user_db         | user.updated                 | user.registered                                   |
| **order-service**        | Order CRUD, state    | 8083 | order_db        | order.created, order.updated | -                                                 |
| **product-service**      | Catalog, inventory  | 8084 | product_db      | product.updated, stock.reserved | -                                              |
| **payment-service**      | Payment, webhooks    | 8085 | payment_db      | payment.completed, payment.failed | order.created                                |
| **notification-service**| Email/push/SMS       | 8086 | notification_db | -                            | order.created, payment.completed, user.registered |

---

## 9. API Design

- **Style**: REST; idempotency keys for POST/PUT where needed (e.g. payment).
- **Gateway routes**: `/api/v1/users/**`, `/api/v1/orders/**`, `/api/v1/products/**`, `/api/v1/payments/**`, `/api/v1/notifications/**`; `/auth/**` for login/refresh.
- **Versioning**: URL path (`/api/v1/...`); OpenAPI 3.0 per domain.
- **Auth**: `Authorization: Bearer <JWT>`; gateway forwards `X-User-Id`, `X-Roles`.
- **Idempotency**: `Idempotency-Key` header for payment and order creation.

---

## 10. Event-Driven Architecture

- **Topics**: `order.events`, `payment.events`, `user.events`, `product.events`.
- **Payload**: JSON; `eventId`, `eventType`, `timestamp`, `aggregateId`, `payload`; schema registry optional.
- **Guarantees**: At-least-once; idempotent consumers; DLQ for failed messages.

---

## 11. DevOps Architecture

- **Source**: GitHub; main/develop; feature branches; PR required for main.
- **CI (GitHub Actions)**: On push/PR: build, test, container build, push to ECR.
- **CD**: On merge to main (or release tag): deploy to dev → staging → production (manual approval for prod).
- **Environments**: dev, staging, prod; each with EKS cluster (or namespaces), RDS, MSK, config.

---

## 12. Kubernetes Architecture

- **Cluster**: Amazon EKS; node groups in private subnets.
- **Namespaces**: `microservices`, `kafka`, `observability`, `ingress`.
- **Key resources**: Ingress (NGINX or ALB Ingress Controller); API Gateway + microservices Deployments/Services; liveness/readiness probes; resource limits; ConfigMap/Secret; External Secrets for AWS Secrets Manager.

---

## 13. Production Components Checklist

- **Infrastructure**: VPC, subnets, NAT, security groups, IAM roles.
- **Data**: RDS Multi-AZ, backups; ElastiCache; MSK or K8s Kafka.
- **Security**: WAF (optional), TLS (ACM), network policies, least-privilege IAM.
- **Observability**: Log aggregation, metrics, tracing, alerting.
- **DR/Backup**: RDS backups/snapshots; runbook and restore tests.

---

## 14. Security

- **Network**: No public DB/cache; services in private subnets; ALB/Ingress in public.
- **Identity**: OAuth2/JWT; short-lived access token; refresh token rotation; API Gateway validates JWT.
- **Secrets**: AWS Secrets Manager; K8s Secrets via External Secrets or CSI.
- **Data**: TLS in transit; encryption at rest; bcrypt for passwords; input validation, parameterized queries, rate limiting, audit logging.

---

## 15. Development Timeline (Phases and Steps)

**Phase 1 – Foundation (Weeks 1–3)**  
1. Repo structure, coding standards, branching strategy.  
2. Scaffold: API Gateway, Config Server, Eureka, Dockerfiles, base POM.  
3. CI pipeline: build, test, Docker build, push to ECR.  
4. Terraform: VPC, EKS, RDS, ECR, Parameter Store placeholders.

**Phase 2 – Core Services (Weeks 4–7)**  
5. Auth service: login, JWT, refresh; DB schema; Config client.  
6. User service: profile CRUD; register event to Kafka.  
7. Order service: order CRUD, state machine; publish order events.  
8. Product service: catalog CRUD, inventory; product.updated events.  
9. Integrate with Gateway, discovery, Resilience4j.

**Phase 3 – Events and Cross-Cutting (Weeks 8–10)**  
10. Kafka setup; define topics and event schemas.  
11. Payment service: create payment, webhook; consume order.created; publish payment events.  
12. Notification service: consume order/payment/user events; send email (e.g. SES).  
13. Distributed tracing (OpenTelemetry); structured logging; health and readiness.

**Phase 4 – Production Readiness (Weeks 11–13)**  
14. Security hardening: secrets rotation, RBAC, network policies, WAF (optional).  
15. K8s production manifests: HPA, PDB, resource limits, probes; Ingress and TLS.  
16. CD pipeline: deploy to dev/staging/prod; approval gates.  
17. Runbooks, alerting, and one DR/restore test.

**Phase 5 – Deploy and Stabilize (Weeks 14–15)**  
18. Production deployment; smoke and E2E tests.  
19. Load testing and tuning (DB, cache, Kafka).  
20. Documentation (API docs, ADRs, runbooks) and handover.

---

## 16. Other Requirements (Summary)

- **Documentation**: OpenAPI per service; ADRs; runbooks for ops.  
- **Testing**: Unit (JUnit 5), integration (Testcontainers), contract (Pact optional), E2E for critical flows.  
- **Compliance**: Audit logs for auth and payment; data retention and deletion procedure.  
- **Scalability**: Stateless services; DB connection pooling; cache for hot reads; Kafka consumer scaling.
