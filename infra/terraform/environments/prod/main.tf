terraform {
  required_version = ">= 1.5.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "db_password" {
  type      = string
  sensitive = true
}

variable "n8n_webhook_token" {
  type      = string
  sensitive = true
  default   = "gf_sec_2026_89a7f6d5c4b3a2e1"
}

# Importamos el rol preexistente de AWS Academy (prohibido crear roles nuevos)
data "aws_iam_role" "lab_role" {
  name = "LabRole"
}

module "networking" {
  source                = "../../modules/networking"
  project_name          = "gymfood"
  environment           = "prod"
  vpc_cidr              = "10.0.2.0/24"
  public_subnet_a_cidr  = "10.0.2.0/26"
  public_subnet_b_cidr  = "10.0.2.64/26"
  private_subnet_a_cidr = "10.0.2.128/26"
  private_subnet_b_cidr = "10.0.2.192/26"
}

module "frontend_s3" {
  source        = "../../modules/frontend_s3"
  project_name  = "gymfood"
  environment   = "prod"
  force_destroy = false
}

module "ecr" {
  source       = "../../modules/ecr"
  project_name = "gymfood"
  environment  = "prod"
}

module "rds" {
  source                  = "../../modules/rds"
  project_name            = "gymfood"
  environment             = "prod"
  instance_class          = "db.t3.small"
  allocated_storage       = 50
  multi_az                = true
  backup_retention_period = 7
  skip_final_snapshot     = false
  db_password             = var.db_password
  private_subnet_ids      = module.networking.private_subnet_ids
  db_sg_id                = module.networking.db_sg_id
}

module "compute" {
  source              = "../../modules/compute"
  project_name        = "gymfood"
  environment         = "prod"
  aws_region          = var.aws_region
  vpc_id              = module.networking.vpc_id
  public_subnet_ids   = module.networking.public_subnet_ids
  private_subnet_ids  = module.networking.private_subnet_ids
  alb_sg_id           = module.networking.alb_sg_id
  bastion_sg_id       = module.networking.bastion_sg_id
  app_sg_id           = module.networking.app_sg_id
  instance_type       = "t3.medium"
  min_size            = 2
  desired_capacity    = 2
  max_size            = 4
  auth_image          = module.ecr.auth_repository_url
  notifications_image = module.ecr.notifications_repository_url
  db_host             = module.rds.endpoint
  db_port             = module.rds.port
  db_name             = module.rds.db_name
  db_password         = var.db_password
  n8n_webhook_token   = var.n8n_webhook_token
}

output "vpc_creada_id" {
  description = "ID de la VPC desplegada en AWS"
  value       = module.networking.vpc_id
}

output "lab_role_arn" {
  description = "ARN del rol de AWS Academy"
  value       = data.aws_iam_role.lab_role.arn
}

output "alb_dns" {
  value = module.compute.alb_dns_name
}

output "bastion_ip" {
  value = module.compute.bastion_public_ip
}

output "asg_name" {
  value = module.compute.asg_name
}

output "frontend_bucket_name" {
  value = module.frontend_s3.bucket_name
}

output "frontend_website_url" {
  value = module.frontend_s3.website_url
}

output "ecr_auth_url" {
  value = module.ecr.auth_repository_url
}

output "ecr_notifications_url" {
  value = module.ecr.notifications_repository_url
}

output "rds_endpoint" {
  value = module.rds.endpoint
}
