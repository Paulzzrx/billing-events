# ---------- S3: payment receipts ----------
resource "aws_s3_bucket" "receipts" {
  bucket = var.receipts_bucket_name

  # Lets "terraform destroy" remove the bucket even if it still has receipts (fine for a demo).
  force_destroy = true
}

resource "aws_s3_bucket_public_access_block" "receipts" {
  bucket = aws_s3_bucket.receipts.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# ---------- SQS: ChargePaid events + dead-letter queue ----------
resource "aws_sqs_queue" "charge_paid_dlq" {
  name                      = "${var.charge_paid_queue_name}-dlq"
  message_retention_seconds = 1209600 # 14 days, time to investigate failures
}

resource "aws_sqs_queue" "charge_paid" {
  name                       = var.charge_paid_queue_name
  visibility_timeout_seconds = 30
  receive_wait_time_seconds  = 10 # long polling by default

  # After max_receive_count failed attempts, SQS moves the message to the DLQ.
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.charge_paid_dlq.arn
    maxReceiveCount     = var.max_receive_count
  })
}
