package com.paulzzrx.billing.charge

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A charge ("cobranca") sent to a customer.
 * Status rules live in ChargeService: PENDING -> PAID or PENDING -> CANCELED.
 */
@Entity
@Table(name = "charges")
class Charge(
    @Column(nullable = false)
    var customerName: String,

    @Column(nullable = false)
    var customerEmail: String,

    // CPF (11 digits) or CNPJ (14 digits), digits only
    @Column(nullable = false, length = 14)
    var document: String,

    @Column(nullable = false, precision = 12, scale = 2)
    var amount: BigDecimal,

    @Column(nullable = false)
    var dueDate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: ChargeStatus = ChargeStatus.PENDING,

    var paidAt: Instant? = null,

    var receiptKey: String? = null,

    @Column(nullable = false)
    var createdAt: Instant = Instant.now().truncatedTo(ChronoUnit.MILLIS),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
