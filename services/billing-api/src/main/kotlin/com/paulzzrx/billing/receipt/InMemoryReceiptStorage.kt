package com.paulzzrx.billing.receipt

import org.slf4j.LoggerFactory

/** Keeps receipts in a map. Used by the "local" profile (no LocalStack) and by unit tests. */
class InMemoryReceiptStorage : ReceiptStorage {
    private val log = LoggerFactory.getLogger(javaClass)

    val receipts = mutableMapOf<String, String>()

    override fun save(key: String, content: String) {
        receipts[key] = content
        log.info("[in-memory] receipt stored at {}", key)
    }
}
