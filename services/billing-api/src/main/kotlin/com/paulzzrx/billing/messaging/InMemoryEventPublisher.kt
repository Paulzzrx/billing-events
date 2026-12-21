package com.paulzzrx.billing.messaging

import org.slf4j.LoggerFactory

/** Keeps events in a list. Used by the "local" profile (no LocalStack) and by unit tests. */
class InMemoryEventPublisher : EventPublisher {
    private val log = LoggerFactory.getLogger(javaClass)

    val events = mutableListOf<ChargePaidEvent>()

    override fun publish(event: ChargePaidEvent) {
        events.add(event)
        log.info("[in-memory] ChargePaid event {} for charge {}", event.eventId, event.chargeId)
    }
}
