package com.paulzzrx.notifications.worker;

import com.paulzzrx.notifications.config.AwsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

/**
 * Reads the "charge-paid" queue in a loop (long polling).
 * Success -> delete the message. Failure -> keep it; after 3 receives SQS moves it to the DLQ.
 */
@Component
@ConditionalOnProperty(name = "app.worker.polling-enabled", havingValue = "true", matchIfMissing = true)
public class ChargePaidPoller {

    private static final Logger log = LoggerFactory.getLogger(ChargePaidPoller.class);

    private final SqsClient sqsClient;
    private final ChargePaidHandler handler;
    private final String queueName;
    private String queueUrl;

    public ChargePaidPoller(SqsClient sqsClient, ChargePaidHandler handler, AwsProperties props) {
        this.sqsClient = sqsClient;
        this.handler = handler;
        this.queueName = props.chargePaidQueue();
    }

    // fixedDelay: the next poll starts 1s after the previous one finished.
    @Scheduled(fixedDelayString = "${app.worker.poll-delay-ms:1000}")
    public void poll() {
        try {
            pollOnce();
        } catch (Exception e) {
            // e.g. LocalStack not running yet. Log and try again on the next tick.
            log.warn("Could not poll SQS queue '{}': {}", queueName, e.getMessage());
        }
    }

    /** Receives up to 10 messages and handles each one. Returns how many were processed successfully. */
    public int pollOnce() {
        ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                .queueUrl(queueUrl())
                .maxNumberOfMessages(10)
                .waitTimeSeconds(10) // long polling: wait up to 10s for messages
                .build();

        int processed = 0;
        for (Message message : sqsClient.receiveMessage(request).messages()) {
            try {
                handler.handle(message.body());
                sqsClient.deleteMessage(d -> d.queueUrl(queueUrl()).receiptHandle(message.receiptHandle()));
                processed++;
            } catch (Exception e) {
                // Not deleted: the message becomes visible again and will be retried.
                log.error("Failed to process message {}: {}", message.messageId(), e.getMessage());
            }
        }
        return processed;
    }

    private String queueUrl() {
        if (queueUrl == null) {
            queueUrl = sqsClient.getQueueUrl(r -> r.queueName(queueName)).queueUrl();
        }
        return queueUrl;
    }
}
