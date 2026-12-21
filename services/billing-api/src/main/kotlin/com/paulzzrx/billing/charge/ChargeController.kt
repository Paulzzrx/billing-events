package com.paulzzrx.billing.charge

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
@RequestMapping("/charges")
@Tag(name = "Charges")
class ChargeController(private val service: ChargeService) {

    @PostMapping
    @Operation(summary = "Create a charge (status starts as PENDING)")
    fun create(@Valid @RequestBody request: CreateChargeRequest): ResponseEntity<ChargeResponse> {
        val charge = service.create(request)
        return ResponseEntity
            .created(URI.create("/charges/${charge.id}"))
            .body(ChargeResponse.from(charge))
    }

    @GetMapping
    @Operation(summary = "List all charges")
    fun list(): List<ChargeResponse> = service.list().map(ChargeResponse::from)

    @GetMapping("/{id}")
    @Operation(summary = "Get one charge")
    fun get(@PathVariable id: Long): ChargeResponse = ChargeResponse.from(service.get(id))

    @PostMapping("/{id}/pay")
    @Operation(summary = "Mark as paid (idempotent): stores a receipt in S3 and publishes ChargePaid to SQS")
    fun pay(@PathVariable id: Long): ChargeResponse = ChargeResponse.from(service.pay(id))

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a PENDING charge")
    fun cancel(@PathVariable id: Long): ChargeResponse = ChargeResponse.from(service.cancel(id))
}
