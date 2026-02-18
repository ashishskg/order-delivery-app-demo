# E2E and Load Testing

## E2E (Smoke / Critical Paths)

Suggested flows to automate (e.g. Postman, REST Assured, or Playwright):

1. **Auth**
   - POST `/auth/register` with `{ "email": "e2e@test.com", "password": "password123" }` → 200, body contains `accessToken`, `refreshToken`.
   - POST `/auth/login` with same credentials → 200, tokens.
   - POST `/auth/refresh` with `{ "refreshToken": "<refresh_token>" }` → 200, new tokens.

2. **User profile**
   - GET `/api/v1/users/me` with `Authorization: Bearer <token>` and `X-User-Id: <user_id>` → 200 (or 404 if profile not yet created by consumer).
   - PUT `/api/v1/users/me` with body `{ "name": "E2E User" }` and same headers → 200.

3. **Product and order**
   - GET `/api/v1/products` → 200, list.
   - POST `/api/v1/orders` with `X-User-Id` and body `{ "items": [ { "productId": "<id>", "quantity": 1, "price": 10.00 } ] }` → 200, order created.
   - GET `/api/v1/orders/<orderId>` with same user → 200.

4. **Payment**
   - GET or POST `/api/v1/payments` (as per API) with `Idempotency-Key` → 200.
   - POST `/api/v1/payments/<paymentId>/complete` → 200.

Run these against a deployed environment (e.g. staging) after each release; fail the pipeline if critical path fails.

## Load Testing

- **Tool**: k6, Gatling, or Apache JMeter.
- **Scenarios**:
  - Login + list products + create order: 50–100 concurrent users, ramp-up 1 min, hold 5 min.
  - Read-heavy: GET products and GET orders: 200 concurrent, 10 min.
- **Targets (from NFRs)**:
  - P95 latency < 500 ms for read APIs.
  - P95 < 2 s for write + event publish.
- **Where to run**: From a dedicated runner (EC2 or GitHub Actions) against staging/prod; avoid overloading shared DB in dev.
- **Tuning**: Use results to tune connection pools (DB, Kafka), HPA thresholds, and cache (ElastiCache) where applicable.

## Example k6 script (minimal)

```javascript
import http from 'k6/http';
import { check } from 'k6';
export const options = {
  vus: 50,
  duration: '2m',
};
export default function () {
  const res = http.get('http://localhost:8080/api/v1/products');
  check(res, { 'status 200': (r) => r.status === 200 });
}
```

Run: `k6 run script.js` (against your gateway URL).
