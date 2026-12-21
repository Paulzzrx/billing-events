# By default this provider talks to LocalStack (http://localhost:4566).
# To target real AWS: set use_localstack = false and use your normal AWS credentials
# (see infra/terraform/README.md). Nothing else in the code changes.
provider "aws" {
  region = var.aws_region

  # LocalStack's documented default credentials. Not real secrets.
  # With use_localstack = false they are null, so the normal AWS credential chain is used.
  access_key = var.use_localstack ? "test" : null
  secret_key = var.use_localstack ? "test" : null

  # LocalStack has no real account behind it, so skip the checks that call AWS.
  skip_credentials_validation = var.use_localstack
  skip_metadata_api_check     = var.use_localstack
  skip_requesting_account_id  = var.use_localstack
  s3_use_path_style           = var.use_localstack

  dynamic "endpoints" {
    for_each = var.use_localstack ? [1] : []
    content {
      s3  = var.localstack_endpoint
      sqs = var.localstack_endpoint
    }
  }

  default_tags {
    tags = {
      Project   = "billing-events"
      ManagedBy = "terraform"
    }
  }
}
