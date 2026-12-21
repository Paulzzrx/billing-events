package com.paulzzrx.billing.integration

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.paulzzrx.billing.messaging.ChargePaidEvent
import com.paulzzrx.billing.messaging.SqsEventPublisher
import com.paulzzrx.billing.receipt.S3ReceiptStorage
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.testcontainers.containers.localstack.LocalStackContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.sqs.SqsClient
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Talks to a real LocalStack container (S3 + SQS). Needs Docker, so it is tagged
 * "integration" and excluded from the default `./gradlew test`. CI runs it with
 * `./gradlew :services:billing-api:integrationTest`.
 */
@Tag("integration")
@Testcontainers
class LocalStackIntegrationTest {

    companion object {
        // 4.14.0 is the last free Community tag (newer LocalStack images need an auth token).
        @Container
        @JvmStatic
        val localstack: LocalStackContainer = LocalStackContainer(DockerImageName.parse("localstack/localstack:4.14.0"))
            .withServices(LocalStackContainer.Service.S3, LocalStackContainer.Service.SQS)
    }

    private val credentials = StaticCredentialsProvider.create(
        AwsBasicCredentials.create(localstack.accessKey, localstack.secretKey),
    )

    private val s3 = S3Client.builder()
        .endpointOverride(localstack.endpoint)
        .region(Region.of(localstack.region))
        .credentialsProvider(credentials)
        .forcePathStyle(true)
        .build()

    private val sqs = SqsClient.builder()
        .endpointOverride(localstack.endpoint)
        .region(Region.of(localstack.region))
        .credentialsProvider(credentials)
        .build()

    @Test
    fun `S3ReceiptStorage uploads the receipt to the bucket`() {
        s3.createBucket { it.bucket("receipts-it") }

        S3ReceiptStorage(s3, "receipts-it").save("receipts/charge-1.txt", "PAYMENT RECEIPT #1")

        val stored = s3.getObjectAsBytes { it.bucket("receipts-it").key("receipts/charge-1.txt") }.asUtf8String()
        assertEquals("PAYMENT RECEIPT #1", stored)
    }

    @Test
    fun `SqsEventPublisher sends the ChargePaid event as JSON`() {
        val queueUrl = sqs.createQueue { it.queueName("charge-paid-it") }.queueUrl()
        val objectMapper = jacksonObjectMapper().findAndRegisterModules()
        val event = ChargePaidEvent(
            eventId = "evt-123",
            chargeId = 1,
            customerName = "Maria Silva",
            customerEmail = "maria@example.com",
            amount = BigDecimal("10.00"),
            paidAt = Instant.now(),
            receiptKey = "receipts/charge-1.txt",
        )

        SqsEventPublisher(sqs, objectMapper, "charge-paid-it").publish(event)

        val messages = sqs.receiveMessage { it.queueUrl(queueUrl).waitTimeSeconds(5) }.messages()
        assertEquals(1, messages.size)
        assertTrue(messages[0].body().contains("\"eventId\":\"evt-123\""))
    }
}
