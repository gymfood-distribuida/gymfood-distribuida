variable "project_name" {
  type    = string
  default = "gymfood"
}

variable "environment" {
  type = string
}

variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "web_callback_urls" {
  description = "URLs de retorno permitidas para Angular SPA (Cognito exige HTTPS excepto localhost)"
  type        = list(string)
  default     = ["http://localhost:4200", "http://localhost:4200/callback"]
}

variable "web_logout_urls" {
  type    = list(string)
  default = ["http://localhost:4200"]
}

variable "public_https_domain" {
  description = "Dominio HTTPS publico (sslip.io) para habilitar URLs de callback y logout en Cognito"
  type        = string
  default     = ""
}

variable "mobile_desktop_callback_urls" {
  description = "URLs de retorno y deep links para Expo Mobile y Electron Desktop"
  type        = list(string)
  default     = ["http://localhost:8082", "http://localhost:8082/callback", "gymfood://callback"]
}

variable "mobile_desktop_logout_urls" {
  type    = list(string)
  default = ["http://localhost:8082", "gymfood://logout"]
}