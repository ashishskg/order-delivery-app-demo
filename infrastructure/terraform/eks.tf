# EKS cluster (minimal for placeholder - use aws-eks module in production)
data "aws_eks_cluster" "main" {
  name = module.eks.cluster_name
  depends_on = [module.eks]
}

data "aws_eks_cluster_auth" "main" {
  name = module.eks.cluster_name
  depends_on = [module.eks]
}

module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "~> 20.0"

  cluster_name    = "${var.project_name}-${var.environment}"
  cluster_version = "1.29"
  vpc_id          = aws_vpc.main.id
  subnet_ids      = aws_subnet.private[*].id

  enable_cluster_creator_admin_permissions = true

  eks_managed_node_groups = {
    default = {
      instance_types = var.eks_node_instance_types
      min_size       = 1
      max_size       = 5
      desired_size   = var.eks_desired_size
    }
  }
}
