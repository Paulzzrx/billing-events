package com.paulzzrx.notifications.worker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paulzzrx.notifications.notification.Notification;
import com.paulzzrx.notifications.notification.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles one SQS message body: parse JSON, skip duplicates, save a Notification, "send" the e-mail.
 * Throws an exception when the message is invalid, so the poller does NOT delete it.
 */
@Component
public class ChargePaidHandler {

    private static final Logger log = LoggerFactory.getLogger(ChargePaidHandler.class);

    private final ObjectMapper objectMapper;
    private final NotificationRepository repository;

    public ChargePaidHandler(ObjectMapper objectMapper, NotificationRepository repository) {
        this.objectMapper = objectMapper;
        this.repository = repository;
    }

    @Transactional
    public void handle(String messageBody) {
        ChargePaidEvent event = parse(messageBody);

        if (repository.existsByEventId(event.eventId())) {
            log.info("Event {} was already processed, ignoring duplicate", event.eventId());
            return;
        }

        String text = "Hi %s, we received your payment of BRL %s for charge #%d. Thank you!"
                .formatted(event.customerName(), event.amount(), event.chargeId());

        // No real e-mail: we only log it and keep a record.
        log.info("Sending e-mail to {}: {}", event.customerEmail(), text);
        repository.save(new Notification(event.eventId(), event.chargeId(), event.customerEmail(), text, event.amount()));
    }

    private ChargePaidEvent parse(String messageBody) {
        try {
            ChargePaidEvent event = objectMapper.readValue(messageBody, ChargePaidEvent.class);
            if (event.eventId() == null || event.chargeId() == null || event.customerEmail() == null) {
                throw new InvalidMessageException("Missing required fields in message: " + messageBody);
            }
            return event;
        } catch (JsonProcessingException e) {
            throw new InvalidMessageException("Message is not valid JSON: " + messageBody);
        }
    }

    public static class InvalidMessageException extends RuntimeException {
        public InvalidMessageException(String message) {
            super(message);
        }
    }
}
