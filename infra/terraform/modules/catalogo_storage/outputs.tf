output "catalogo_table_name" {
  value = aws_dynamodb_table.catalogo.name
}

output "catalogo_table_arn" {
  value = aws_dynamodb_table.catalogo.arn
}

output "media_bucket_name" {
  value = aws_s3_bucket.media.id
}

output "media_bucket_url" {
  value = "https://${aws_s3_bucket.media.bucket_regional_domain_name}"
}
