Microservice Application – Planned Document

1. Functional Requirements





User management: Registration, login, profile, roles (admin/user), JWT-based auth.



Order/Core domain: Create, read, update, cancel orders; order status lifecycle.



Product/Catalog: CRUD products, categories, search, inventory visibility.



Payment: Initiate payment, webhook/callback handling, idempotency.



Notification: Email/push/SMS (event-driven from order/payment events).



Reporting/Analytics: Aggregated views (orders, revenue); read from event store or reporting DB.



Admin: User/product/order management, config overrides (where allowed).



2. Non-Functional Requirements







Area



Requirement





Availability



99.9% uptime; multi-AZ for critical components.





Performance



P95 latency &lt; 500ms for read APIs; &lt; 2s for write + event publish.





Scalability



Horizontal scaling per service; Kafka consumer groups; K8s HPA.





Resilience



Circuit breakers, retries, timeouts, bulkheads; graceful degradation.





Security



TLS everywhere, secrets in AWS Secrets Manager, OAuth2/JWT, RBAC, encryption at rest.





Observability



Distributed tracing (e.g. OpenTelemetry), centralized logs, metrics (Prometheus), alerts.





Compliance



Audit logs, data retention, GDPR-ready (anonymization/deletion).



3. High-Level System Design

flowchart TB
  subgraph clients [Clients]
    Web[Web App]
    Mobile[Mobile]
  end

  subgraph edge [Edge]
    CDN[CloudFront CDN]
    ALB[ALB / API Gateway]
  end

  subgraph gateway [API Layer]
    APIGW[API Gateway]
  end

  subgraph discovery [Discovery and Config]
    Eureka[Eureka / Service Discovery]
    Config[Config Server]
  end

  subgraph services [Microservices]
    Auth[Auth Service]
    User[User Service]
    Order[Order Service]
    Product[Product Service]
    Payment[Payment Service]
    Notify[Notification Service]
  end

  subgraph messaging [Event Bus]
    Kafka[Apache Kafka]
  end

  subgraph data [Data]
    RDS[(RDS MySQL)]
    Cache[ElastiCache]
  end

  clients --> CDN
  CDN --> ALB
  ALB --> APIGW
  APIGW --> Eureka
  APIGW --> Auth
  APIGW --> User
  APIGW --> Order
  APIGW --> Product
  APIGW --> Payment
  services --> Eureka
  services --> Config
  services --> Kafka
  services --> RDS
  services --> Cache





Flow: Client → CloudFront → ALB → API Gateway → Service Discovery → Microservices. Services use Config Server, Kafka for events, and RDS/ElastiCache for persistence/cache.



4. Detailed System Design





API Gateway: Single entry; routing, rate limiting, JWT validation, request/response transformation. (Spring Cloud Gateway or AWS API Gateway + Lambda/custom backend.)



Service discovery: Eureka (or AWS Cloud Map); services register and resolve by logical name; health checks.



Config Server: Centralized config (Git-backed or AWS Parameter Store/Secrets Manager); Spring Cloud Config client per service; encryption for sensitive keys.



Resilience: Resilience4j (circuit breaker, retry, timeout, bulkhead); fallbacks and optional caching for reads.



Distributed tracing: OpenTelemetry SDK; trace ID propagation (W3C); export to AWS X-Ray or Jaeger; correlation with logs.



Security: OAuth2 Resource Server + JWT; API Gateway validates token and forwards user context; service-to-service: mTLS or IAM/auth token; secrets from AWS Secrets Manager.



Event-driven: Kafka topics per domain event (e.g. order.created, payment.completed); producers with idempotency; consumers with at-least-once and idempotent handlers; dead-letter handling.



5. Tech Stack







Layer



Technology





Runtime



Java 21, Spring Boot 3.2+ (or 4.x when GA)





API



Spring WebFlux / Web, Spring Cloud Gateway





Discovery



Spring Cloud Netflix Eureka or AWS Cloud Map





Config



Spring Cloud Config Server + Git or AWS SSM Parameter Store





Messaging



Apache Kafka (AWS MSK or self-managed on K8s)





DB



Amazon RDS for MySQL (multi-AZ); per-service DB or schema





Cache



Amazon ElastiCache for Redis (sessions, response cache)





Containers



Docker; base image Eclipse Temurin 21





Orchestration



Kubernetes (EKS)





CI/CD



GitHub Actions; build, test, image push (ECR), deploy to EKS





IaC



Terraform or AWS CDK for AWS and optionally K8s





Observability



OpenTelemetry, AWS X-Ray, CloudWatch Logs/Metrics, Prometheus + Grafana (optional)



6. Databases and AWS Services





Primary data: Amazon RDS for MySQL (Multi-AZ); one DB cluster with separate schemas per service (or separate RDS instances for strict isolation).



Cache: Amazon ElastiCache for Redis (session store, API response cache).



Message broker: Amazon MSK (Kafka) or self-managed Kafka on EKS.



Secrets: AWS Secrets Manager (DB credentials, API keys, JWT signing keys).



Config: AWS Systems Manager Parameter Store (or Git for Spring Config Server).



Object storage: S3 (documents, exports, static assets).



DNS/CDN: Route 53, CloudFront.



7. Database Design (Logical)





auth_db: users (id, email, password_hash, roles, created_at), refresh_tokens.



user_db: profiles (user_id, name, address, preferences), audit_log.



order_db: orders (id, user_id, status, total, created_at), order_items (order_id, product_id, quantity, price).



product_db: products, categories, inventory (product_id, quantity, reserved).



payment_db: payments (id, order_id, amount, status, idempotency_key, external_id).



notification_db: notifications (id, user_id, channel, payload, status, sent_at).

Each service owns its schema; no direct cross-DB access; use events for consistency.



8. Microservice Breakdown







Service



Responsibility



Port (example)



DB



Events Published



Events Consumed





api-gateway



Routing, auth, rate limit



8080



-



-



-





config-server



Central config



8888



-



-



-





auth-service



Login, JWT issue/validate, refresh



8081



auth_db



user.registered



-





user-service



Profile, registration (or delegate to auth)



8082



user_db



user.updated



user.registered





order-service



Order CRUD, state machine



8083



order_db



order.created, order.updated



product.updated (optional)





product-service



Catalog, inventory



8084



product_db



product.updated, stock.reserved



-





payment-service



Payment initiation, webhooks



8085



payment_db



payment.completed, payment.failed



order.created





notification-service



Email/push/SMS



8086



notification_db



-



order.created, payment.completed, user.registered



9. API Design





Style: REST for synchronous APIs; idempotency keys for POST/PUT where needed (e.g. payment).



Gateway routes: /api/users/**, /api/orders/**, /api/products/**, /api/payments/**, /api/notifications/**; /auth/** for login/refresh.



Versioning: URL path (/api/v1/orders) or header; OpenAPI 3.0 specs per domain.



Auth: Authorization: Bearer <JWT>; gateway validates and forwards X-User-Id, X-Roles.



Idempotency: Idempotency-Key header for payment and order creation; store key in DB and return same response on replay.



10. Event-Driven Architecture

flowchart LR
  subgraph producers [Producers]
    OrderS[Order Service]
    PaymentS[Payment Service]
    UserS[User Service]
  end

  subgraph kafka [Kafka]
    T1[order.events]
    T2[payment.events]
    T3[user.events]
  end

  subgraph consumers [Consumers]
    PaymentS2[Payment Service]
    NotifyS[Notification Service]
    Analytics[Analytics]
  end

  OrderS --> T1
  PaymentS --> T2
  UserS --> T3
  T1 --> PaymentS2
  T1 --> NotifyS
  T2 --> NotifyS
  T3 --> NotifyS
  T1 --> Analytics
  T2 --> Analytics





Topics: order.events, payment.events, user.events (or single domain.events with type header).



Payload: JSON; include eventId, eventType, timestamp, aggregateId, payload; schema registry optional but recommended (Avro/JSON Schema).



Guarantees: At-least-once; idempotent consumers; DLQ for failed messages; retention and compaction policy per topic.



11. DevOps Architecture





Source: GitHub; main/develop branches; feature branches; PR required for main.



CI (GitHub Actions):





On push/PR: build (Maven/Gradle), unit tests, integration tests, static analysis (e.g. SonarQube), container build and push to Amazon ECR.



CD:





On merge to main (or release tag): deploy to dev → staging → production (manual approval for prod); deploy = update K8s manifests (Helm or Kustomize) and apply to EKS.



Environments: dev, staging, prod; each with own EKS cluster (or namespaces), RDS, MSK, and config (Parameter Store path per env).



12. Kubernetes Architecture





Cluster: Amazon EKS; node groups in private subnets; Fargate or EC2 nodes.



Namespaces: microservices, kafka, observability, ingress.



Key resources:





Ingress: NGINX Ingress or AWS ALB Ingress Controller; TLS termination; route to API Gateway service.



API Gateway: Deployment + Service (ClusterIP); replica count or HPA.



Microservices: One Deployment + Service per service; liveness/readiness probes; resource limits; ConfigMap/Secret for non-sensitive config and for Spring profile (e.g. spring.profiles.active=prod).



Config Server: Deployment + Service; optional sidecar to pull from Git/Parameter Store.



Kafka: Strimzi operator or Helm (Kafka + Zookeeper/KRaft) in kafka namespace; external access via NodePort or LoadBalancer for MSK alternative.



Secrets: External Secrets Operator or CSI driver to sync AWS Secrets Manager into K8s Secrets; apps mount as env or files.



13. Production Components Checklist





Infrastructure: VPC, public/private subnets, NAT, security groups, IAM roles for EKS and RDS.



Data: RDS Multi-AZ, backups, parameter groups; ElastiCache cluster; MSK cluster (or K8s Kafka) with replication.



Security: WAF (optional) in front of ALB; TLS certs (ACM); network policies in K8s; least-privilege IAM and DB users.



Observability: Log aggregation (CloudWatch or EFK); metrics (Prometheus + Grafana or CloudWatch); tracing (X-Ray or Jaeger); alerting (PagerDuty/Slack via SNS).



DR/Backup: RDS automated backups and snapshots; S3 versioning for artifacts; runbook and restore tests.



14. Security





Network: No public DB/cache; services in private subnets; only ALB/Ingress in public subnets.



Identity: OAuth2/JWT; short-lived access token; refresh token rotation; API Gateway validates JWT and injects claims.



Secrets: No secrets in code or config repo; AWS Secrets Manager + IAM; K8s Secrets from External Secrets or CSI.



Data: TLS in transit; RDS/ElastiCache encryption at rest; hash passwords (bcrypt); PII encryption if required.



Application: Input validation; parameterized queries; CORS; rate limiting; audit logging for sensitive actions.



15. Development Timeline (Phases and Steps)

Phase 1 – Foundation (Weeks 1–3)  





Repo structure (monorepo or multi-repo), coding standards, branching strategy.



Scaffold: API Gateway, Config Server, Eureka (or Cloud Map), Dockerfiles, base POM.



CI pipeline: build, test, Docker build, push to ECR.



Terraform/CDK: VPC, EKS cluster, RDS (empty), ECR, Parameter Store/Secrets Manager placeholders.

Phase 2 – Core Services (Weeks 4–7)
5. Auth service: login, JWT issue/validate, refresh; DB schema; Config client.
6. User service: profile CRUD; register event to Kafka.
7. Order service: order CRUD, state machine; publish order events.
8. Product service: catalog CRUD, inventory; optional product.updated events.
9. Integrate services with Gateway routes and service discovery; basic resilience (Resilience4j).

Phase 3 – Events and Cross-Cutting (Weeks 8–10)
10. Kafka setup (MSK or K8s); define topics and event schemas.
11. Payment service: create payment, webhook handler; consume order.created; publish payment events.
12. Notification service: consume order/payment/user events; send email (e.g. SES).
13. Distributed tracing (OpenTelemetry + X-Ray or Jaeger); structured logging; health and readiness.

Phase 4 – Production Readiness (Weeks 11–13)
14. Security hardening: secrets rotation, RBAC, network policies, WAF (optional).
15. K8s production manifests: HPA, PDB, resource limits, probes; Ingress and TLS.
16. CD pipeline: deploy to dev/staging/prod; approval gates.
17. Runbooks, alerting, and one DR/restore test.

Phase 5 – Deploy and Stabilize (Weeks 14–15)
18. Production deployment; smoke and E2E tests.
19. Load testing and tuning (DB, cache, Kafka).
20. Documentation (API docs, ADRs, runbooks) and handover.



16. Other Requirements (Summary)





Documentation: OpenAPI per service; ADRs for key decisions; runbooks for ops.  



Testing: Unit (JUnit 5), integration (Testcontainers for DB/Kafka), contract (Pact optional), E2E for critical flows.  



Compliance: Audit logs for auth and payment; data retention and deletion procedure.  



Scalability: Stateless services; DB connection pooling; cache for hot reads; Kafka consumer scaling.



Deliverable

A single planned document (e.g. docs/MICROSERVICE_APPLICATION_PLAN.md) can be created in the repo containing the above sections. Implementation will follow the phases and steps in order; each phase can have its own checklist and acceptance criteria in the same document or in separate phase files.