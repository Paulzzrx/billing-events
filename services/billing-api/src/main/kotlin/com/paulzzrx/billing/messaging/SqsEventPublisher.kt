package com.paulzzrx.billing.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import software.amazon.awssdk.services.sqs.SqsClient
import software.amazon.awssdk.services.sqs.model.SendMessageRequest

class SqsEventPublisher(
    private val sqsClient: SqsClient,
    private val objectMapper: ObjectMapper,
    private val queueName: String,
) : EventPublisher {

    // Looked up once, on first use, so the app can start even if the queue does not exist yet.
    private val queueUrl: String by lazy {
        sqsClient.getQueueUrl { it.queueName(queueName) }.queueUrl()
    }

    override fun publish(event: ChargePaidEvent) {
        val request = SendMessageRequest.builder()
            .queueUrl(queueUrl)
            .messageBody(objectMapper.writeValueAsString(event))
            .build()
        sqsClient.sendMessage(request)
    }
}
