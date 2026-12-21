package com.paulzzrx.notifications.worker;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;

/** Same JSON shape that billing-api publishes. Unknown fields are ignored. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ChargePaidEvent(
        String eventId,
        String type,
        Long chargeId,
        String customerName,
        String customerEmail,
        BigDecimal amount,
        Instant paidAt,
        String receiptKey
) {
}
