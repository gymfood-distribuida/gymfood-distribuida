resource "aws_ecr_repository" "auth" {
  name                 = "${var.project_name}-${var.environment}-ms-01-auth"
  image_tag_mutability = "MUTABLE"
  force_delete         = true

  tags = { Name = "${var.project_name}-${var.environment}-ms-01-auth" }
}

resource "aws_ecr_repository" "notifications" {
  name                 = "${var.project_name}-${var.environment}-ms-08-notificaciones"
  image_tag_mutability = "MUTABLE"
  force_delete         = true

  tags = { Name = "${var.project_name}-${var.environment}-ms-08-notificaciones" }
}

locals {
  lifecycle_policy = jsonencode({
    rules = [
      {
        rulePriority = 1
        description  = "Conservar solo las 5 imagenes mas recientes"
        selection = {
          tagStatus   = "any"
          countType   = "imageCountMoreThan"
          countNumber = 5
        }
        action = { type = "expire" }
      }
    ]
  })
}

resource "aws_ecr_lifecycle_policy" "auth" {
  repository = aws_ecr_repository.auth.name
  policy     = local.lifecycle_policy
}

resource "aws_ecr_lifecycle_policy" "notifications" {
  repository = aws_ecr_repository.notifications.name
  policy     = local.lifecycle_policy
}
