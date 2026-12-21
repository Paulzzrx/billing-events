output "receipts_bucket_name" {
  description = "Name of the receipts bucket."
  value       = aws_s3_bucket.receipts.bucket
}

output "charge_paid_queue_url" {
  description = "URL of the ChargePaid queue."
  value       = aws_sqs_queue.charge_paid.url
}

output "charge_paid_dlq_url" {
  description = "URL of the dead-letter queue."
  value       = aws_sqs_queue.charge_paid_dlq.url
}
