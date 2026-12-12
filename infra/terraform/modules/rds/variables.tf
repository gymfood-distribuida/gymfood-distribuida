variable "project_name" { default = "gymfood" }
variable "environment" { type = string }

variable "instance_class" { type = string }
variable "allocated_storage" { type = number }
variable "multi_az" { type = bool }
variable "backup_retention_period" { type = number }
variable "skip_final_snapshot" { type = bool }

variable "db_name" { default = "gymfood_auth" }
variable "db_username" { default = "gymfood_user" }
variable "db_password" {
  type      = string
  sensitive = true
}

variable "private_subnet_ids" { type = list(string) }
variable "db_sg_id" { type = string }
