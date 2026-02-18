# Microservice Application

Production-ready microservice application built with **Spring Boot 3**, **Java 21**, **Kafka**, **Kubernetes**, and **AWS**. Includes service discovery, API gateway, config server, resilience, distributed tracing, and event-driven architecture.

## Architecture Overview

- **API Gateway** – Single entry; routing, JWT validation, rate limiting.
- **Config Server** – Centralized configuration (Git / AWS Parameter Store).
- **Eureka** – Service discovery.
- **Microservices** – Auth, User, Order, Product, Payment, Notification.
- **Event bus** – Apache Kafka (order, payment, user events).
- **Data** – Amazon RDS (MySQL) per service schema; ElastiCache (Redis) for cache/session.

## Repository Layout (Monorepo)

```
microservice-apps/
├── services/
│   ├── api-gateway/
│   ├── config-server/
│   ├── eureka-server/
│   ├── auth-service/
│   ├── user-service/
│   ├── order-service/
│   ├── product-service/
│   ├── payment-service/
│   └── notification-service/
├── infrastructure/     # Terraform / CDK
├── k8s/                # Kubernetes manifests (Kustomize/Helm)
├── .github/workflows/  # CI/CD
├── docs/               # Plan, ADRs, runbooks
└── pom.xml             # Parent POM
```

## Prerequisites

- Java 21
- Maven 3.9+
- Docker
- (Optional) Kubernetes (minikube/kind) and Terraform for full stack

## Quick Start

1. **Build all services**
   ```bash
   mvn clean install -DskipTests
   ```

2. **Run infrastructure (Config, Eureka, Kafka)**  
   See `docs/MICROSERVICE_APPLICATION_PLAN.md` and `docker-compose.yml` for local setup.

3. **Run services**  
   Start config-server and eureka first, then api-gateway and each microservice (see each service README or `docker-compose`).

## Documentation

- [Application Plan](docs/MICROSERVICE_APPLICATION_PLAN.md) – Full specification (functional/non-functional, design, timeline).
- [Coding Standards](docs/CODING_STANDARDS.md)
- [Branching Strategy](docs/BRANCHING_STRATEGY.md)
- [Deployment](docs/DEPLOYMENT.md) – Local and AWS deployment steps.
- [Runbook](docs/RUNBOOK.md) – Ops procedures (restart, logs, scale, rollback, DR).
- [Security](docs/SECURITY.md) – Network, identity, secrets, data, compliance.
- [E2E and Load Testing](docs/E2E_AND_LOAD_TESTING.md) – Smoke tests and load test guidance.
- [K8s](k8s/README.md) – Kubernetes manifests and Kustomize.
- [Infrastructure](infrastructure/README.md) – Terraform usage.

## License

Proprietary / MIT as applicable.
