package com.paulzzrx.billing.charge

class ChargeNotFoundException(id: Long) : RuntimeException("Charge $id not found")

class InvalidChargeStatusException(message: String) : RuntimeException(message)
