# Deployment Guide

## Local (Docker Compose + Maven)

**Important:** Start Docker MySQL first (`docker-compose up -d`), wait until MySQL is ready (~30 s), then run every Spring Boot service with **`MYSQL_PORT=53306`**. If you see **`Connection refused`** or **`Communications link failure`**, Docker MySQL is not running—run `docker-compose up -d` and wait before starting the app. If you see `Access denied for user 'auth'@'localhost'`, the app is using local MySQL (3306)—use Docker and set `MYSQL_PORT=53306`.

**Start in this order:** Eureka first, then backend services, then API Gateway last (so the gateway can discover services in Eureka).

1. **Start infrastructure**
   ```bash
   docker-compose up -d
   ```
   This starts MySQL on host port **53306** (container 3306) and Kafka (9092), so it won’t clash with a local MySQL (3306/33060). The first time the MySQL container runs, `docker/mysql-init/01-databases-and-users.sql` creates databases (`auth_db`, `user_db`, `order_db`, `product_db`, `payment_db`, `notification_db`) and users (`auth`/`auth`, `user`/`user`, etc.). When starting Spring Boot apps, set `MYSQL_PORT=53306`. If you had already started MySQL before this init was added, remove the volume and start again (`docker-compose down -v`, then `docker-compose up -d`) or run the SQL in `docker/mysql-init/01-databases-and-users.sql` manually. Create DB schemas: `auth_db`, `user_db`, `order_db`, `product_db`, `payment_db`, `notification_db` (e.g. via MySQL client or a one-off init script).

2. **Start Eureka** (must be first)
   ```bash
   mvn -f services/eureka-server/pom.xml spring-boot:run
   ```
   Leave running; check http://localhost:8761 to confirm it is up.

3. **Start Config Server**
   ```bash
   mvn -f services/config-server/pom.xml spring-boot:run
   ```

4. **Start backend services** (in separate terminals; use `MYSQL_PORT=53306` so they register with Eureka)
   ```bash
   MYSQL_PORT=53306 mvn -f services/auth-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/user-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/order-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/product-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/payment-service/pom.xml spring-boot:run
   MYSQL_PORT=53306 mvn -f services/notification-service/pom.xml spring-boot:run
   ```
   Or: `export MYSQL_PORT=53306` then run each `mvn -f services/<name>/pom.xml spring-boot:run`.

5. **Start API Gateway** (after backend services are registering in Eureka)
   ```bash
   mvn -f services/api-gateway/pom.xml spring-boot:run
   ```

6. **Verify**
   - Eureka: http://localhost:8761 (dashboard; check that auth-service, api-gateway are listed)
   - Gateway: http://localhost:8080
   - Auth via gateway: `POST http://localhost:8080/auth/login` with `{"email":"...","password":"..."}`  
   - If you get **404** on `/auth/login` via the gateway: Eureka or auth-service is not running. Start Eureka first, then auth-service (so it registers), then the gateway. To test auth without the gateway: `POST http://localhost:8081/auth/login` (auth-service directly).
   - If the API Gateway fails with **"Port 8080 was already in use"** (and Eureka errors like "Connection pool shut down"): another process is using 8080. Stop it (e.g. `lsof -i :8080` then `kill <PID>`), or run the gateway on another port: `mvn -f services/api-gateway/pom.xml spring-boot:run -Dspring-boot.run.jvmArguments="-Dserver.port=18080"` and use http://localhost:18080 for the gateway.

## AWS (Terraform + EKS)

1. **Terraform**
   - Copy `infrastructure/terraform/terraform.tfvars.example` to `terraform.tfvars` and set `aws_region`, `environment`, `db_password` (or `TF_VAR_db_password`).
   - Optional: configure S3 backend for state in `main.tf`.
   - Run: `cd infrastructure/terraform && terraform init && terraform plan && terraform apply`.

2. **Create DB schemas** on RDS (same as local: auth_db, user_db, order_db, product_db, payment_db, notification_db).

3. **Build and push images** (CI does this on push; for manual):
   - Build each service JAR: `mvn -f services/<service>/pom.xml package -DskipTests`
   - Build Docker image and push to ECR (use ECR URLs from Terraform output).

4. **Deploy to EKS**
   - Update K8s manifests with ECR image URLs (or use overlay with image transformer).
   - `kubectl apply -k k8s/` (or use CD workflow).
   - Configure Ingress host and TLS; point DNS (Route 53) to ALB.

5. **Secrets**
   - Store DB credentials and JWT secret in AWS Secrets Manager.
   - Use External Secrets Operator or CI to inject into K8s Secrets and mount into pods.

## Environments

- **dev**: Auto-deploy on push to `main` (CD workflow).
- **staging**: Deploy from main with staging overlay/environment.
- **production**: Deploy from main with manual approval (GitHub environment protection); use prod overlay and prod RDS/MSK.
