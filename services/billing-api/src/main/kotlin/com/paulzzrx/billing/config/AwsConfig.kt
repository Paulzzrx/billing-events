package com.paulzzrx.billing.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.paulzzrx.billing.messaging.EventPublisher
import com.paulzzrx.billing.messaging.SqsEventPublisher
import com.paulzzrx.billing.receipt.ReceiptStorage
import com.paulzzrx.billing.receipt.S3ReceiptStorage
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.sqs.SqsClient
import java.net.URI

/**
 * Real AWS clients (pointing to LocalStack by default).
 * Active in every profile except "local", which uses in-memory fakes instead.
 */
@Configuration
@Profile("!local")
class AwsConfig(private val props: AwsProperties) {

    // LocalStack accepts any credentials; "test"/"test" are its documented defaults (not secrets).
    private val credentials = StaticCredentialsProvider.create(
        AwsBasicCredentials.create(props.accessKey, props.secretKey),
    )

    @Bean
    fun s3Client(): S3Client {
        val builder = S3Client.builder()
            .region(Region.of(props.region))
            .credentialsProvider(credentials)
            // LocalStack serves buckets as http://localhost:4566/<bucket>
            .forcePathStyle(true)
        if (!props.endpoint.isNullOrBlank()) builder.endpointOverride(URI.create(props.endpoint))
        return builder.build()
    }

    @Bean
    fun sqsClient(): SqsClient {
        val builder = SqsClient.builder()
            .region(Region.of(props.region))
            .credentialsProvider(credentials)
        if (!props.endpoint.isNullOrBlank()) builder.endpointOverride(URI.create(props.endpoint))
        return builder.build()
    }

    @Bean
    fun receiptStorage(s3Client: S3Client): ReceiptStorage = S3ReceiptStorage(s3Client, props.receiptsBucket)

    @Bean
    fun eventPublisher(sqsClient: SqsClient, objectMapper: ObjectMapper): EventPublisher =
        SqsEventPublisher(sqsClient, objectMapper, props.chargePaidQueue)
}
