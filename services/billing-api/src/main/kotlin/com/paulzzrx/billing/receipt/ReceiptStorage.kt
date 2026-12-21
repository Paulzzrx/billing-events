package com.paulzzrx.billing.receipt

/** Stores payment receipts. Real implementation: S3. Local profile and tests: in-memory. */
interface ReceiptStorage {
    fun save(key: String, content: String)
}
