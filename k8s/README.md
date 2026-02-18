# Kubernetes Manifests

## Layout

- **base/**: Shared resources (namespace, configmap, eureka, config-server, api-gateway, ingress). Use as template for other services (auth-service, user-service, order-service, product-service, payment-service, notification-service): same pattern with different image names and ports.
- **kustomization.yaml**: Builds base; for environment-specific config use **overlays** (e.g. `overlays/dev`, `overlays/prod`).

## Deploying other services

For each microservice (auth-service, user-service, order-service, product-service, payment-service, notification-service), add under `base/`:

1. `<service>-deployment.yaml`: Deployment with image `<service>:tag`, correct containerPort (8081–8086), envFrom configMapRef and optional secretRef, resource limits, liveness/readiness probes.
2. `<service>-service.yaml`: Service ClusterIP exposing the deployment port.
3. Optionally HPA (HorizontalPodAutoscaler) for the deployment.

Reference them in `kustomization.yaml` under `resources:`.

## Apply

```bash
# From repo root
kubectl apply -f k8s/base/namespace.yaml
kubectl apply -k k8s/
# Or with overlay: kustomize build k8s/overlays/prod | kubectl apply -f -
```

## Images

Replace `image: api-gateway:latest` with ECR URLs in overlay or CI:

- `$ECR_REGISTRY/$ECR_REPOSITORY/api-gateway:$IMAGE_TAG`

Use the same for eureka-server, config-server, and all microservices.
