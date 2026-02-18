# Runbook – Microservice Application

## Prerequisites

- kubectl configured for the target cluster (EKS)
- AWS CLI (for ECR, Secrets Manager, RDS)
- Access to GitHub Actions and repo secrets

## Common Operations

### 1. Restart a service

```bash
kubectl rollout restart deployment/<service-name> -n microservices
# e.g. api-gateway, auth-service, order-service
kubectl rollout status deployment/api-gateway -n microservices
```

### 2. View logs

```bash
kubectl logs -f deployment/api-gateway -n microservices
kubectl logs -l app=order-service -n microservices --tail=100
```

### 3. Scale a deployment

```bash
kubectl scale deployment/order-service --replicas=5 -n microservices
```

### 4. Check health

```bash
kubectl get pods -n microservices
kubectl describe pod <pod-name> -n microservices
# Service health: curl https://api.example.com/actuator/health (via Ingress)
```

### 5. Database connectivity (RDS)

- Ensure RDS security group allows traffic from EKS node security group on port 3306.
- Secrets: DB credentials in AWS Secrets Manager; sync to K8s via External Secrets Operator or inject via CI.
- Test from a pod: `kubectl run -it --rm mysql-client --image=mysql:8 --restart=Never -n microservices -- mysql -h <rds-endpoint> -u admin -p`

### 6. Kafka (MSK or in-cluster)

- Bootstrap servers in ConfigMap/Secret: `KAFKA_BOOTSTRAP`.
- List consumer groups: use Kafka CLI or MSK console.
- If a consumer is lagging: scale the consumer deployment or check for errors in logs.

### 7. Secrets rotation

- Update secret in AWS Secrets Manager.
- If using External Secrets Operator: trigger a sync or restart the ESO pod.
- Restart affected deployments so they pick up new env: `kubectl rollout restart deployment/auth-service -n microservices`

### 8. Rollback

```bash
kubectl rollout undo deployment/api-gateway -n microservices
kubectl rollout history deployment/api-gateway -n microservices
```

### 9. DR / Restore (RDS)

- RDS automated backups: restore from snapshot in AWS Console (RDS → Snapshots → Restore).
- Point app to new RDS endpoint via config/secret and restart services.

## Alerting

- Configure SNS topics for CloudWatch alarms (CPU, memory, RDS connections, Kafka lag).
- On-call: use PagerDuty/Slack integration with SNS or Prometheus Alertmanager.

## Contacts

- Platform / DevOps: [team contact]
- Database: [DBA or RDS owner]
- Security: [security team]
