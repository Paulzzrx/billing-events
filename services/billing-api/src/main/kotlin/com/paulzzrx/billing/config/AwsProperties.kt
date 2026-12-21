package com.paulzzrx.billing.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Values from the "app.aws" section of application.yml. */
@ConfigurationProperties(prefix = "app.aws")
data class AwsProperties(
    val region: String,
    // LocalStack: http://localhost:4566. Leave empty to use the real AWS endpoints.
    val endpoint: String?,
    val accessKey: String,
    val secretKey: String,
    val receiptsBucket: String,
    val chargePaidQueue: String,
)
