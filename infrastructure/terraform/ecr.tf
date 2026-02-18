# ECR repositories for each service
locals {
  service_names = [
    "api-gateway",
    "config-server",
    "eureka-server",
    "auth-service",
    "user-service",
    "order-service",
    "product-service",
    "payment-service",
    "notification-service"
  ]
}

resource "aws_ecr_repository" "services" {
  for_each = toset(local.service_names)
  name     = "${var.project_name}/${each.value}"
  image_tag_mutability = "MUTABLE"
  image_scanning_configuration {
    scan_on_push = true
  }
  tags = {
    Name = "${var.project_name}-${each.value}"
  }
}
