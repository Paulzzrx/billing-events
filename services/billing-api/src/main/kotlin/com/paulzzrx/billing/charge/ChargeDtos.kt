package com.paulzzrx.billing.charge

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.FutureOrPresent
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** Request body for POST /charges. Bean Validation checks the format before the service runs. */
data class CreateChargeRequest(
    @field:NotBlank
    val customerName: String?,

    @field:NotBlank
    @field:Email
    val customerEmail: String?,

    @field:NotBlank
    @field:Pattern(regexp = "\\d{11}|\\d{14}", message = "must be a CPF (11 digits) or CNPJ (14 digits), numbers only")
    val document: String?,

    @field:NotNull
    @field:DecimalMin(value = "0.01", message = "must be greater than zero")
    @field:Digits(integer = 10, fraction = 2)
    val amount: BigDecimal?,

    @field:NotNull
    @field:FutureOrPresent
    val dueDate: LocalDate?,
)

data class ChargeResponse(
    val id: Long,
    val customerName: String,
    val customerEmail: String,
    val document: String,
    val amount: BigDecimal,
    val dueDate: LocalDate,
    val status: ChargeStatus,
    val paidAt: Instant?,
    val receiptKey: String?,
    val createdAt: Instant,
) {
    companion object {
        fun from(charge: Charge) = ChargeResponse(
            id = charge.id!!,
            customerName = charge.customerName,
            customerEmail = charge.customerEmail,
            document = charge.document,
            amount = charge.amount,
            dueDate = charge.dueDate,
            status = charge.status,
            paidAt = charge.paidAt,
            receiptKey = charge.receiptKey,
            createdAt = charge.createdAt,
        )
    }
}
