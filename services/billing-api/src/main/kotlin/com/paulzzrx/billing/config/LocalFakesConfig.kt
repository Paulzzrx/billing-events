package com.paulzzrx.billing.config

import com.paulzzrx.billing.messaging.EventPublisher
import com.paulzzrx.billing.messaging.InMemoryEventPublisher
import com.paulzzrx.billing.receipt.InMemoryReceiptStorage
import com.paulzzrx.billing.receipt.ReceiptStorage
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

/** "local" profile: run the API without Docker/LocalStack. Receipts and events stay in memory. */
@Configuration
@Profile("local")
class LocalFakesConfig {

    @Bean
    fun receiptStorage(): ReceiptStorage = InMemoryReceiptStorage()

    @Bean
    fun eventPublisher(): EventPublisher = InMemoryEventPublisher()
}
