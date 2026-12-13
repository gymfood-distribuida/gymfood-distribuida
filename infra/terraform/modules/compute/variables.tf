variable "project_name" { default = "gymfood" }
variable "environment" { type = string }
variable "vpc_id" { type = string }
variable "public_subnet_ids" { type = list(string) }
variable "private_subnet_ids" { type = list(string) }
variable "alb_sg_id" { type = string }
variable "bastion_sg_id" { type = string }
variable "app_sg_id" { type = string }
variable "instance_type" { default = "t3.micro" }
variable "min_size" { default = 1 }
variable "desired_capacity" { default = 1 }
variable "max_size" { default = 1 }
variable "aws_region" { default = "us-east-1" }
variable "auth_image" { type = string }
variable "notifications_image" { type = string }
variable "catalogo_image" { type = string }
variable "inventario_image" { type = string }
variable "catalogo_table_name" { type = string }
variable "media_bucket_name" { type = string }
variable "db_host" { type = string }
variable "db_port" { default = 5432 }
variable "db_name" { default = "gymfood_auth" }
variable "db_username" { default = "gymfood_user" }
variable "db_password" {
  type      = string
  sensitive = true
}
variable "n8n_webhook_token" {
  type      = string
  sensitive = true
}
variable "cognito_user_pool_id" {
  type = string
}
variable "cognito_issuer_uri" {
  type = string
}
variable "frontend_website_url" {
  type = string
}
variable "root_admin_email" {
  type      = string
  sensitive = true
}
variable "internal_service_key" {
  type      = string
  sensitive = true
}