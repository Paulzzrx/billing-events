package com.paulzzrx.billing.charge

import com.paulzzrx.billing.messaging.InMemoryEventPublisher
import com.paulzzrx.billing.receipt.InMemoryReceiptStorage
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Business rules of ChargeService.
 * Uses a real H2 database (@DataJpaTest) and in-memory fakes instead of S3/SQS.
 */
@DataJpaTest
@Import(ChargeService::class, ChargeServiceTest.FakesConfig::class)
class ChargeServiceTest {

    @TestConfiguration
    class FakesConfig {
        @Bean
        fun receiptStorage() = InMemoryReceiptStorage()

        @Bean
        fun eventPublisher() = InMemoryEventPublisher()
    }

    @Autowired lateinit var service: ChargeService
    @Autowired lateinit var receipts: InMemoryReceiptStorage
    @Autowired lateinit var events: InMemoryEventPublisher

    // The fakes are Spring beans shared between tests, so start each test with them empty.
    @BeforeEach
    fun clearFakes() {
        receipts.receipts.clear()
        events.events.clear()
    }

    private fun newRequest(amount: String = "150.00") = CreateChargeRequest(
        customerName = "Maria Silva",
        customerEmail = "maria@example.com",
        document = "12345678901",
        amount = BigDecimal(amount),
        dueDate = LocalDate.now().plusDays(7),
    )

    @Test
    fun `new charge starts as PENDING`() {
        val charge = service.create(newRequest())

        assertNotNull(charge.id)
        assertEquals(ChargeStatus.PENDING, charge.status)
    }

    @Test
    fun `paying a pending charge marks it PAID, stores a receipt and publishes one event`() {
        val charge = service.create(newRequest())

        val paid = service.pay(charge.id!!)

        assertEquals(ChargeStatus.PAID, paid.status)
        assertNotNull(paid.paidAt)
        assertEquals("receipts/charge-${charge.id}.txt", paid.receiptKey)
        assertTrue(receipts.receipts.getValue(paid.receiptKey!!).contains("Maria Silva"))
        assertEquals(1, events.events.size)
    }

    @Test
    fun `ChargePaid event carries the charge data`() {
        val charge = service.create(newRequest(amount = "99.90"))

        service.pay(charge.id!!)

        val event = events.events.single()
        assertEquals(charge.id, event.chargeId)
        assertEquals(BigDecimal("99.90"), event.amount)
        assertEquals("maria@example.com", event.customerEmail)
        assertEquals("ChargePaid", event.type)
        assertTrue(event.eventId.isNotBlank())
    }

    @Test
    fun `paying twice is idempotent and publishes only one event`() {
        val charge = service.create(newRequest())

        val first = service.pay(charge.id!!)
        val firstPaidAt = first.paidAt
        val second = service.pay(charge.id!!)

        assertEquals(ChargeStatus.PAID, second.status)
        assertEquals(firstPaidAt, second.paidAt)
        assertEquals(1, events.events.size)
        assertEquals(1, receipts.receipts.size)
    }

    @Test
    fun `a canceled charge cannot be paid`() {
        val charge = service.create(newRequest())
        service.cancel(charge.id!!)

        assertThrows<InvalidChargeStatusException> { service.pay(charge.id!!) }
        assertTrue(events.events.isEmpty())
    }

    @Test
    fun `cancel moves a pending charge to CANCELED`() {
        val charge = service.create(newRequest())

        val canceled = service.cancel(charge.id!!)

        assertEquals(ChargeStatus.CANCELED, canceled.status)
    }

    @Test
    fun `canceling twice returns the same canceled charge`() {
        val charge = service.create(newRequest())

        service.cancel(charge.id!!)
        val again = service.cancel(charge.id!!)

        assertEquals(ChargeStatus.CANCELED, again.status)
    }

    @Test
    fun `a paid charge cannot be canceled`() {
        val charge = service.create(newRequest())
        service.pay(charge.id!!)

        assertThrows<InvalidChargeStatusException> { service.cancel(charge.id!!) }
    }

    @Test
    fun `unknown charge throws ChargeNotFoundException`() {
        assertThrows<ChargeNotFoundException> { service.get(999_999) }
        assertThrows<ChargeNotFoundException> { service.pay(999_999) }
    }
}
