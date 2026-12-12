data "aws_caller_identity" "current" {}
data "aws_region" "current" {}

locals {
  bucket_name      = "${var.project_name}-${var.environment}-web-${data.aws_caller_identity.current.account_id}"
  website_endpoint = "${local.bucket_name}.s3-website-${data.aws_region.current.id}.amazonaws.com"
}

resource "terraform_data" "frontend" {
  input = {
    bucket_name   = local.bucket_name
    region        = data.aws_region.current.id
    force_destroy = var.force_destroy
  }

  provisioner "local-exec" {
    interpreter = ["bash", "-c"]
    command     = <<-EOT
      BUCKET="${self.input.bucket_name}"
      REGION="${self.input.region}"
      if ! aws s3api head-bucket --bucket "$BUCKET" 2>/dev/null; then
        if [ "$REGION" = "us-east-1" ]; then
          aws s3api create-bucket --bucket "$BUCKET"
        else
          aws s3api create-bucket --bucket "$BUCKET" --create-bucket-configuration LocationConstraint="$REGION"
        fi
      fi
      aws s3api put-public-access-block --bucket "$BUCKET" --public-access-block-configuration "BlockPublicAcls=false,IgnorePublicAcls=false,BlockPublicPolicy=false,RestrictPublicBuckets=false"
      aws s3api put-bucket-website --bucket "$BUCKET" --website-configuration '{"IndexDocument":{"Suffix":"index.html"},"ErrorDocument":{"Key":"index.html"}}'
      POLICY=$(printf '{"Version":"2012-10-17","Statement":[{"Sid":"PublicReadAssets","Effect":"Allow","Principal":"*","Action":["s3:GetObject"],"Resource":"arn:aws:s3:::%s/*"}]}' "$BUCKET")
      aws s3api put-bucket-policy --bucket "$BUCKET" --policy "$POLICY"
    EOT
  }

  provisioner "local-exec" {
    when        = destroy
    interpreter = ["bash", "-c"]
    command     = "aws s3 rb \"s3://${self.input.bucket_name}\" --force || true"
  }
}
