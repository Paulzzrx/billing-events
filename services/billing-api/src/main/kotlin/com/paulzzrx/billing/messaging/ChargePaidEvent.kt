package com.paulzzrx.billing.messaging

import java.math.BigDecimal
import java.time.Instant

/** JSON message sent to the "charge-paid" SQS queue. The worker reads this same shape. */
data class ChargePaidEvent(
    val eventId: String,
    val chargeId: Long,
    val customerName: String,
    val customerEmail: String,
    val amount: BigDecimal,
    val paidAt: Instant,
    val receiptKey: String,
    val type: String = "ChargePaid",
)
