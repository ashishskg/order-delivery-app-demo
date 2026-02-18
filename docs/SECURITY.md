# Security

## Network

- **VPC**: Services run in private subnets; only ALB/Ingress in public subnets.
- **RDS / ElastiCache**: No public access; allow only EKS node security group (or VPC CIDR).
- **K8s Network Policies**: Restrict pod-to-pod traffic by namespace and label (e.g. only API Gateway can talk to auth-service).

## Identity and Access

- **API**: OAuth2/JWT; API Gateway validates `Authorization: Bearer <token>` and forwards `X-User-Id`, `X-Roles`.
- **Service-to-service**: Prefer IAM (IRSA on EKS) or internal JWT; avoid long-lived shared secrets.
- **RBAC**: Kubernetes RBAC for cluster access; IAM for AWS (EKS, RDS, Secrets Manager, ECR).

## Secrets

- **No secrets in code or config repo.** Use AWS Secrets Manager (or Parameter Store for non-sensitive config).
- **K8s**: Inject via External Secrets Operator or AWS Secrets Manager CSI driver; mount as env or file.
- **Rotation**: Rotate DB and JWT signing keys periodically; update Secrets Manager and restart affected services.

## Data

- **TLS**: All external and internal traffic over TLS (ALB termination; optional mTLS between services).
- **Encryption at rest**: RDS and ElastiCache encryption enabled; S3 bucket encryption.
- **Passwords**: Bcrypt in auth-service; never log or expose.

## Application

- **Input validation**: Jakarta Validation on all DTOs; sanitize and parameterize queries.
- **Rate limiting**: At API Gateway (or WAF) to prevent abuse.
- **Audit logging**: Log auth events (login, refresh) and payment events; retain per compliance.

## Compliance

- **Audit logs**: Retain per policy; use CloudWatch Logs retention or export to S3.
- **Data retention and deletion**: Procedure for user data deletion (GDPR); anonymize or purge in all service DBs and caches.
