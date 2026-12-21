package com.paulzzrx.billing

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class BillingApiApplication

fun main(args: Array<String>) {
    runApplication<BillingApiApplication>(*args)
}
