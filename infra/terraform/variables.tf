variable "aws_region" {
  description = "AWS region (LocalStack accepts any region)."
  type        = string
  default     = "us-east-1"
}

variable "use_localstack" {
  description = "true = create resources in LocalStack; false = real AWS."
  type        = bool
  default     = true
}

variable "localstack_endpoint" {
  description = "LocalStack edge URL used for S3 and SQS when use_localstack = true."
  type        = string
  default     = "http://localhost:4566"
}

variable "receipts_bucket_name" {
  description = "S3 bucket that stores payment receipts. Must be globally unique on real AWS."
  type        = string
  default     = "billing-receipts"
}

variable "charge_paid_queue_name" {
  description = "SQS queue that receives ChargePaid events."
  type        = string
  default     = "charge-paid"
}

variable "max_receive_count" {
  description = "How many times a message can be received before it is moved to the DLQ."
  type        = number
  default     = 3
}
