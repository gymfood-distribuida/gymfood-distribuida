output "bucket_name" { value = terraform_data.frontend.output.bucket_name }
output "website_endpoint" { value = local.website_endpoint }
output "website_url" { value = "http://${local.website_endpoint}" }
