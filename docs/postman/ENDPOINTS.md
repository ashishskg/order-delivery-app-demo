# API Endpoints to Test

Use the **Postman collection** `Microservices-API.postman_collection.json` in this folder, or call the API Gateway at **http://localhost:8080** with the paths below.

---

## Base URL

- **Via API Gateway (recommended):** `http://localhost:8080`
- **Direct (bypass gateway):** auth `:8081`, user `:8082`, order `:8083`, product `:8084`, payment `:8085`, notification `:8086`

---

## Auth (`/auth`)

| Method | Path | Body | Description |
|--------|------|------|-------------|
| POST | `/auth/register` | `{ "email": "...", "password": "..." }` | Register (min password 8) → returns `userId`, tokens |
| POST | `/auth/login` | `{ "email": "...", "password": "..." }` | Login → returns `userId`, `accessToken`, `refreshToken` (use **userId** in `X-User-Id`, not email) |
| POST | `/auth/refresh` | `{ "refreshToken": "..." }` | Get new access token |

---

## Users – Profiles (`/api/v1/users`)

All require header **`X-User-Id`**: use the **`userId`** from the login/register response (not the email). The auth API returns `userId` in the JSON so you can set it as `X-User-Id` for these calls.

| Method | Path | Headers | Body | Description |
|--------|------|---------|------|-------------|
| GET | `/api/v1/users/me` | X-User-Id | — | Get my profile |
| PUT | `/api/v1/users/me` | X-User-Id | `{ "name", "address", "preferences" }` | Update my profile |
| GET | `/api/v1/users/{userId}` | X-User-Id | — | Get profile by userId |

---

## Orders (`/api/v1/orders`)

All require **`X-User-Id`**.

| Method | Path | Headers | Body / Params | Description |
|--------|------|---------|----------------|-------------|
| POST | `/api/v1/orders` | X-User-Id | `{ "items": [ { "productId", "quantity", "price" } ] }` | Create order |
| GET | `/api/v1/orders` | X-User-Id | — | List my orders |
| GET | `/api/v1/orders/{orderId}` | X-User-Id | — | Get order by id |
| PATCH | `/api/v1/orders/{orderId}/status` | X-User-Id | Query: `status=PAID` (or SHIPPED, DELIVERED, CANCELLED) | Update status |
| POST | `/api/v1/orders/{orderId}/cancel` | X-User-Id | — | Cancel order (only CREATED) |

**Status transitions:** CREATED → CANCELLED | PAID → SHIPPED → DELIVERED.

---

## Products (`/api/v1/products`)

| Method | Path | Body | Description |
|--------|------|------|-------------|
| GET | `/api/v1/products` | — | List (optional `?categoryId=`) |
| GET | `/api/v1/products/{id}` | — | Get by id |
| POST | `/api/v1/products` | `{ "categoryId", "name", "description", "unitPrice", "stockQuantity" }` | Create |
| PUT | `/api/v1/products/{id}` | Same as create | Update |
| DELETE | `/api/v1/products/{id}` | — | Delete |

---

## Payments (`/api/v1/payments`)

| Method | Path | Headers | Body / Params | Description |
|--------|------|---------|----------------|-------------|
| POST | `/api/v1/payments` | X-User-Id, optional Idempotency-Key | `{ "orderId", "amount" }` | Create payment |
| GET | `/api/v1/payments/{paymentId}` | — | — | Get payment |
| POST | `/api/v1/payments/{paymentId}/complete` | — | Optional `?externalId=` | Complete payment |
| POST | `/api/v1/payments/{paymentId}/fail` | — | Optional `?reason=` | Fail payment |

---

## Notifications (`/api/v1/notifications`)

The gateway routes `/api/v1/notifications/**` to the notification service. That service is event-driven (Kafka); there may be no REST endpoints to call. Use **GET** `http://localhost:8086/actuator/health` (direct) to verify the service is up.

---

## Suggested test order

1. **Auth:** Register → Login (collection saves `accessToken` / `refreshToken`).
2. Set **`userId`** (e.g. from JWT `sub` or a test UUID) in collection variables; use it in **X-User-Id** for users/orders/payments.
3. **Products:** Create product (saves `productId`) → List → Get by id.
4. **Orders:** Create order with `productId` (saves `orderId`) → Get my orders → Get by id → Update status or Cancel.
5. **Payments:** Create payment with `orderId` (saves `paymentId`) → Get → Complete or Fail.
6. **Users:** Get my profile → Update my profile.

---

## Import in Postman

1. Open Postman → **Import** → **File** → choose `Microservices-API.postman_collection.json`.
2. Collection variables: **baseUrl** = `http://localhost:8080` (default). Optionally set **userId** after login.
3. Run requests; Login/Register and Create (order, product, payment) scripts will set **accessToken**, **refreshToken**, **orderId**, **productId**, **paymentId** for you.
