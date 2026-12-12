data "aws_caller_identity" "current" {}

resource "aws_cognito_user_pool" "main" {
  name = "${var.project_name}-${var.environment}-users"

  username_attributes      = ["email"]
  auto_verified_attributes = ["email"]

  # Registro público abierto únicamente para CLIENTE; roles privilegiados los asigna ms-01-auth
  admin_create_user_config {
    allow_admin_create_user_only = false
  }

  password_policy {
    minimum_length                   = 8
    require_lowercase                = true
    require_uppercase                = true
    require_numbers                  = true
    require_symbols                  = true
    temporary_password_validity_days = 1
  }

  # TOTP habilitado sin dependencias de SMS/SNS (compatible con AWS Academy LabRole)
  mfa_configuration = "OPTIONAL"

  software_token_mfa_configuration {
    enabled = true
  }

  account_recovery_setting {
    recovery_mechanism {
      name     = "verified_email"
      priority = 1
    }
  }

  schema {
    name                = "email"
    attribute_data_type = "String"
    required            = true
    mutable             = true

    string_attribute_constraints {
      min_length = 5
      max_length = 254
    }
  }

  schema {
    name                = "name"
    attribute_data_type = "String"
    required            = false
    mutable             = true

    string_attribute_constraints {
      min_length = 1
      max_length = 120
    }
  }

  tags = {
    Name        = "${var.project_name}-${var.environment}-user-pool"
    Environment = var.environment
  }
}

resource "aws_cognito_user_pool_domain" "main" {
  domain       = "${var.project_name}-${var.environment}-${data.aws_caller_identity.current.account_id}"
  user_pool_id = aws_cognito_user_pool.main.id
}

# Grupos de identidad (autoridad de permisos de negocio vive en ms-01-auth + PostgreSQL)
resource "aws_cognito_user_group" "admin" {
  name         = "ADMIN"
  user_pool_id = aws_cognito_user_pool.main.id
  description  = "Propietario único de GymFood"
  precedence   = 1
}

resource "aws_cognito_user_group" "jefe" {
  name         = "JEFE"
  user_pool_id = aws_cognito_user_pool.main.id
  description  = "Gestión administrativa y operativa del negocio"
  precedence   = 2
}

resource "aws_cognito_user_group" "empleado" {
  name         = "EMPLEADO"
  user_pool_id = aws_cognito_user_pool.main.id
  description  = "Operaciones asignadas"
  precedence   = 3
}

resource "aws_cognito_user_group" "cliente" {
  name         = "CLIENTE"
  user_pool_id = aws_cognito_user_pool.main.id
  description  = "Clientes registrados de GymFood"
  precedence   = 4
}

# App Client 1: Angular SPA (público sin secreto, Authorization Code + PKCE)
resource "aws_cognito_user_pool_client" "web" {
  name         = "${var.project_name}-${var.environment}-web-client"
  user_pool_id = aws_cognito_user_pool.main.id

  generate_secret                      = false
  allowed_oauth_flows_user_pool_client = true
  allowed_oauth_flows                  = ["code"]
  allowed_oauth_scopes                 = ["openid", "email", "profile"]
  supported_identity_providers         = ["COGNITO"]

  callback_urls = var.public_https_domain != "" ? distinct(concat(var.web_callback_urls, ["https://${var.public_https_domain}/callback"])) : var.web_callback_urls
  logout_urls   = var.public_https_domain != "" ? distinct(concat(var.web_logout_urls, ["https://${var.public_https_domain}/bienvenida"])) : var.web_logout_urls

  explicit_auth_flows = [
    "ALLOW_USER_SRP_AUTH",
    "ALLOW_REFRESH_TOKEN_AUTH"
  ]

  access_token_validity  = 30
  id_token_validity      = 30
  refresh_token_validity = 7

  token_validity_units {
    access_token  = "minutes"
    id_token      = "minutes"
    refresh_token = "days"
  }

  enable_token_revocation       = true
  prevent_user_existence_errors = "ENABLED"
}

# App Client 2: Mobile Expo y Desktop Electron (público sin secreto, Authorization Code + PKCE)
resource "aws_cognito_user_pool_client" "mobile_desktop" {
  name         = "${var.project_name}-${var.environment}-mobile-desktop-client"
  user_pool_id = aws_cognito_user_pool.main.id

  generate_secret                      = false
  allowed_oauth_flows_user_pool_client = true
  allowed_oauth_flows                  = ["code"]
  allowed_oauth_scopes                 = ["openid", "email", "profile"]
  supported_identity_providers         = ["COGNITO"]

  callback_urls = var.mobile_desktop_callback_urls
  logout_urls   = var.mobile_desktop_logout_urls

  explicit_auth_flows = [
    "ALLOW_USER_SRP_AUTH",
    "ALLOW_REFRESH_TOKEN_AUTH"
  ]

  access_token_validity  = 30
  id_token_validity      = 30
  refresh_token_validity = 7

  token_validity_units {
    access_token  = "minutes"
    id_token      = "minutes"
    refresh_token = "days"
  }

  enable_token_revocation       = true
  prevent_user_existence_errors = "ENABLED"
}