data "aws_caller_identity" "current" {}
data "aws_region" "current" {}

resource "aws_dynamodb_table" "catalogo" {
  name         = "${var.project_name}-${var.environment}-catalogo"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "producto_id"

  attribute {
    name = "producto_id"
    type = "S"
  }

  attribute {
    name = "categoria"
    type = "S"
  }

  global_secondary_index {
    name            = "categoria-index"
    hash_key        = "categoria"
    projection_type = "ALL"
  }

  tags = {
    Name        = "${var.project_name}-${var.environment}-catalogo"
    Environment = var.environment
  }
}

resource "aws_s3_bucket" "media" {
  bucket        = "${var.project_name}-${var.environment}-media-${data.aws_caller_identity.current.account_id}"
  force_destroy = var.force_destroy

  tags = {
    Name        = "${var.project_name}-${var.environment}-media"
    Environment = var.environment
  }
}

resource "aws_s3_bucket_public_access_block" "media" {
  bucket = aws_s3_bucket.media.id

  block_public_acls       = false
  block_public_policy     = false
  ignore_public_acls      = false
  restrict_public_buckets = false
}

resource "aws_s3_bucket_policy" "media_public_read" {
  bucket     = aws_s3_bucket.media.id
  depends_on = [aws_s3_bucket_public_access_block.media]

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "PublicReadCatalogMedia"
        Effect    = "Allow"
        Principal = "*"
        Action    = ["s3:GetObject"]
        Resource = [
          "${aws_s3_bucket.media.arn}/productos/*",
          "${aws_s3_bucket.media.arn}/defaults/*"
        ]
      }
    ]
  })
}

resource "aws_s3_bucket_cors_configuration" "media" {
  bucket = aws_s3_bucket.media.id

  cors_rule {
    allowed_headers = ["*"]
    allowed_methods = ["GET", "POST", "PUT"]
    allowed_origins = ["*"]
    expose_headers  = ["ETag"]
    max_age_seconds = 3600
  }
}

locals {
  default_images = fileset("${path.module}/defaults", "*")
}

resource "aws_s3_object" "defaults" {
  for_each = local.default_images

  bucket = aws_s3_bucket.media.id
  key    = "defaults/${each.value}"
  source = "${path.module}/defaults/${each.value}"
  etag   = filemd5("${path.module}/defaults/${each.value}")
  content_type = (
    endswith(lower(each.value), ".png") ? "image/png" :
    endswith(lower(each.value), ".jpg") || endswith(lower(each.value), ".jpeg") ? "image/jpeg" :
    endswith(lower(each.value), ".webp") ? "image/webp" :
    "application/octet-stream"
  )
}
