package com.paulzzrx.billing.charge

import com.paulzzrx.billing.messaging.ChargePaidEvent
import com.paulzzrx.billing.messaging.EventPublisher
import com.paulzzrx.billing.receipt.ReceiptStorage
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class ChargeService(
    private val repository: ChargeRepository,
    private val receiptStorage: ReceiptStorage,
    private val eventPublisher: EventPublisher,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun create(request: CreateChargeRequest): Charge {
        val charge = Charge(
            customerName = request.customerName!!.trim(),
            customerEmail = request.customerEmail!!.trim(),
            document = request.document!!,
            amount = request.amount!!,
            dueDate = request.dueDate!!,
        )
        return repository.save(charge)
    }

    @Transactional(readOnly = true)
    fun list(): List<Charge> = repository.findAll()

    @Transactional(readOnly = true)
    fun get(id: Long): Charge = repository.findById(id).orElseThrow { ChargeNotFoundException(id) }

    /**
     * Marks a charge as paid.
     * Idempotent: paying an already PAID charge returns it unchanged and publishes nothing.
     */
    @Transactional
    fun pay(id: Long): Charge {
        val charge = get(id)

        when (charge.status) {
            ChargeStatus.PAID -> {
                log.info("Charge {} is already paid, returning the same result", id)
                return charge
            }
            ChargeStatus.CANCELED -> throw InvalidChargeStatusException("Charge $id is canceled and cannot be paid")
            ChargeStatus.PENDING -> Unit
        }

        // Millisecond precision: the database does not keep nanoseconds, so the value
        // returned now is the same one returned later (important for idempotent responses).
        val paidAt = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        val receiptKey = "receipts/charge-$id.txt"
        receiptStorage.save(receiptKey, buildReceipt(charge, paidAt))

        charge.status = ChargeStatus.PAID
        charge.paidAt = paidAt
        charge.receiptKey = receiptKey
        repository.save(charge)

        eventPublisher.publish(
            ChargePaidEvent(
                eventId = UUID.randomUUID().toString(),
                chargeId = id,
                customerName = charge.customerName,
                customerEmail = charge.customerEmail,
                amount = charge.amount,
                paidAt = paidAt,
                receiptKey = receiptKey,
            ),
        )
        log.info("Charge {} paid, receipt {} stored and event published", id, receiptKey)
        return charge
    }

    /** Cancels a PENDING charge. Canceling twice is also idempotent. */
    @Transactional
    fun cancel(id: Long): Charge {
        val charge = get(id)

        when (charge.status) {
            ChargeStatus.CANCELED -> return charge
            ChargeStatus.PAID -> throw InvalidChargeStatusException("Charge $id is already paid and cannot be canceled")
            ChargeStatus.PENDING -> Unit
        }

        charge.status = ChargeStatus.CANCELED
        return repository.save(charge)
    }

    /** A small plain-text receipt. In a real system this could be a PDF. */
    private fun buildReceipt(charge: Charge, paidAt: Instant): String =
        """
        PAYMENT RECEIPT
        Charge:   #${charge.id}
        Customer: ${charge.customerName} (${charge.document})
        Amount:   BRL ${charge.amount}
        Due date: ${charge.dueDate}
        Paid at:  $paidAt
        """.trimIndent()
}
