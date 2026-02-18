# Infrastructure (Terraform)

## Layout

- **terraform/**: AWS resources (VPC, EKS, RDS, ECR, SSM Parameter Store).
- **main.tf**: Provider and backend (optional S3).
- **variables.tf**: Input variables; **terraform.tfvars** (git-ignored) or `TF_VAR_*` for secrets.
- **vpc.tf**: VPC, subnets, NAT, route tables.
- **ecr.tf**: ECR repositories per service.
- **rds.tf**: MySQL RDS (single instance for dev; Multi-AZ for prod).
- **eks.tf**: EKS cluster via terraform-aws-modules/eks/aws.
- **ssm_parameter_store.tf**: Placeholder parameters for Eureka URI, Config Server URI, Kafka bootstrap.

## Prerequisites

- Terraform >= 1.5
- AWS CLI configured (or OIDC for CI)
- For EKS: kubectl

## Usage

```bash
cd infrastructure/terraform
cp terraform.tfvars.example terraform.tfvars
# Edit terraform.tfvars: aws_region, environment, project_name, db_password (or export TF_VAR_db_password)
terraform init
terraform plan
terraform apply
```

## Outputs

- **vpc_id**, **private_subnet_ids**, **public_subnet_ids**
- **rds_endpoint** (sensitive)
- **ecr_repository_urls**
- **eks_cluster_name**, **eks_cluster_endpoint**

Use these to configure K8s (e.g. subnets for EKS node groups are already in eks.tf) and to push images to ECR.

## Post-apply

1. Create MySQL schemas on RDS: `auth_db`, `user_db`, `order_db`, `product_db`, `payment_db`, `notification_db`.
2. Store RDS credentials and JWT secret in AWS Secrets Manager (or extend Terraform to create them).
3. Update `kubectl`: `aws eks update-kubeconfig --name <eks_cluster_name> --region <region>`.
