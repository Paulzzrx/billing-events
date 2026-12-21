package com.paulzzrx.billing.receipt

import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.PutObjectRequest

class S3ReceiptStorage(
    private val s3Client: S3Client,
    private val bucket: String,
) : ReceiptStorage {

    override fun save(key: String, content: String) {
        val request = PutObjectRequest.builder()
            .bucket(bucket)
            .key(key)
            .contentType("text/plain; charset=utf-8")
            .build()
        s3Client.putObject(request, RequestBody.fromString(content))
    }
}
