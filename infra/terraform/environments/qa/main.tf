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

variable "root_admin_email" {
  description = "Correo exclusivo del propietario ADMIN de GymFood (sin valor por defecto)"
  type        = string
  sensitive   = true
}

variable "internal_service_key" {
  description = "Clave compartida para comunicación interna autenticada entre ms-01-auth y ms-08-notificaciones"
  type        = string
  sensitive   = true
}

variable "public_https_domain" {
  type    = string
  default = ""
}

data "aws_iam_role" "lab_role" {
  name = "LabRole"
}

module "networking" {
  source                = "../../modules/networking"
  project_name          = "gymfood"
  environment           = "qa"
  vpc_cidr              = "10.0.1.0/24"
  public_subnet_a_cidr  = "10.0.1.0/26"
  public_subnet_b_cidr  = "10.0.1.64/26"
  private_subnet_a_cidr = "10.0.1.128/26"
  private_subnet_b_cidr = "10.0.1.192/26"
}

module "frontend_s3" {
  source        = "../../modules/frontend_s3"
  project_name  = "gymfood"
  environment   = "qa"
  force_destroy = true
}

module "catalogo_storage" {
  source        = "../../modules/catalogo_storage"
  project_name  = "gymfood"
  environment   = "qa"
  force_destroy = true
}

module "ecr" {
  source       = "../../modules/ecr"
  project_name = "gymfood"
  environment  = "qa"
}

module "cognito" {
  source              = "../../modules/cognito"
  project_name        = "gymfood"
  environment         = "qa"
  aws_region          = var.aws_region
  public_https_domain = var.public_https_domain
}

module "rds" {
  source                  = "../../modules/rds"
  project_name            = "gymfood"
  environment             = "qa"
  instance_class          = "db.t3.micro"
  allocated_storage       = 20
  multi_az                = false
  backup_retention_period = 1
  skip_final_snapshot     = true
  db_password             = var.db_password
  private_subnet_ids      = module.networking.private_subnet_ids
  db_sg_id                = module.networking.db_sg_id
}

module "compute" {
  source               = "../../modules/compute"
  project_name         = "gymfood"
  environment          = "qa"
  aws_region           = var.aws_region
  vpc_id               = module.networking.vpc_id
  public_subnet_ids    = module.networking.public_subnet_ids
  private_subnet_ids   = module.networking.private_subnet_ids
  alb_sg_id            = module.networking.alb_sg_id
  bastion_sg_id        = module.networking.bastion_sg_id
  app_sg_id            = module.networking.app_sg_id
  instance_type        = "t3.small"
  min_size             = 1
  desired_capacity     = 1
  max_size             = 1
  auth_image           = module.ecr.auth_repository_url
  notifications_image  = module.ecr.notifications_repository_url
  catalogo_image       = module.ecr.catalogo_repository_url
  inventario_image     = module.ecr.inventario_repository_url
  catalogo_table_name  = module.catalogo_storage.catalogo_table_name
  media_bucket_name    = module.catalogo_storage.media_bucket_name
  db_host              = module.rds.endpoint
  db_port              = module.rds.port
  db_name              = module.rds.db_name
  db_password          = var.db_password
  n8n_webhook_token    = var.n8n_webhook_token
  cognito_user_pool_id = module.cognito.user_pool_id
  cognito_issuer_uri   = module.cognito.issuer_uri
  frontend_website_url = module.frontend_s3.website_url
  root_admin_email     = var.root_admin_email
  internal_service_key = var.internal_service_key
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

output "ecr_catalogo_url" {
  value = module.ecr.catalogo_repository_url
}

output "ecr_inventario_url" {
  value = module.ecr.inventario_repository_url
}

output "catalogo_table_name" {
  value = module.catalogo_storage.catalogo_table_name
}

output "media_bucket_name" {
  value = module.catalogo_storage.media_bucket_name
}

output "media_bucket_url" {
  value = module.catalogo_storage.media_bucket_url
}

output "rds_endpoint" {
  value = module.rds.endpoint
}

output "cognito_user_pool_id" {
  value = module.cognito.user_pool_id
}

output "cognito_issuer_uri" {
  value = module.cognito.issuer_uri
}

output "cognito_hosted_ui_domain" {
  value = module.cognito.hosted_ui_domain
}

output "cognito_web_client_id" {
  value = module.cognito.web_client_id
}

output "cognito_mobile_desktop_client_id" {
  value = module.cognito.mobile_desktop_client_id
}

output "public_https_url" {
  value = var.public_https_domain != "" ? "https://${var.public_https_domain}" : ""
}