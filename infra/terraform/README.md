# Terraform: S3 bucket + SQS queue + DLQ

Creates the AWS resources used by billing-events:

| Resource | Name (default) | Purpose |
|---|---|---|
| `aws_s3_bucket.receipts` | `billing-receipts` | Payment receipts uploaded by billing-api |
| `aws_sqs_queue.charge_paid` | `charge-paid` | ChargePaid events read by notification-worker |
| `aws_sqs_queue.charge_paid_dlq` | `charge-paid-dlq` | Messages that failed 3 times (`maxReceiveCount = 3`) |

## Against LocalStack (default, free)

```bash
# LocalStack must be running (docker compose up localstack)
cd infra/terraform
terraform init
terraform apply -auto-approve
terraform output
```

The provider uses LocalStack's default credentials (`test` / `test`, not real secrets),
points the S3 and SQS endpoints to `http://localhost:4566` and skips the account checks.

`docker compose up` already runs this same Terraform code once, in a short-lived
`terraform` container, before the two services start. Running it again from your machine
is safe: on LocalStack, creating an existing bucket/queue with the same settings is a no-op.

## Against real AWS (same code, different variables)

```bash
# Use your own AWS credentials (aws configure / env vars). Real AWS may cost money.
terraform apply \
  -var="use_localstack=false" \
  -var="receipts_bucket_name=billing-receipts-<something-unique>"
```

With `use_localstack = false` the provider drops the custom endpoints and the fake
credentials, so the normal AWS credential chain is used. Bucket names are global on
real AWS, so pick a unique one. For a team setup you would also add a remote state
backend (S3 + locking) instead of the local `terraform.tfstate` file.
