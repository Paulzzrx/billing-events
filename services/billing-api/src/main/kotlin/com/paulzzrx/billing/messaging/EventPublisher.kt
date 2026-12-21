package com.paulzzrx.billing.messaging

/** Publishes domain events. Real implementation: SQS. Local profile and tests: in-memory. */
interface EventPublisher {
    fun publish(event: ChargePaidEvent)
}
