# Parameter Store placeholders for config (non-sensitive)
resource "aws_ssm_parameter" "eureka_uri" {
  name  = "/${var.project_name}/${var.environment}/eureka/uri"
  type  = "String"
  value = "http://eureka-server.microservices.svc.cluster.local:8761/eureka/"
  tags  = { Name = "${var.project_name}-${var.environment}-eureka-uri" }
}

resource "aws_ssm_parameter" "config_server_uri" {
  name  = "/${var.project_name}/${var.environment}/config/server-uri"
  type  = "String"
  value = "http://config-server.microservices.svc.cluster.local:8888"
  tags  = { Name = "${var.project_name}-${var.environment}-config-uri" }
}

# Placeholder for Kafka bootstrap (override with MSK or K8s Kafka endpoint)
resource "aws_ssm_parameter" "kafka_bootstrap" {
  name  = "/${var.project_name}/${var.environment}/kafka/bootstrap-servers"
  type  = "String"
  value = "kafka.kafka.svc.cluster.local:9092"
  tags  = { Name = "${var.project_name}-${var.environment}-kafka-bootstrap" }
}
