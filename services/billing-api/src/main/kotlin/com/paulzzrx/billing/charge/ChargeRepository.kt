package com.paulzzrx.billing.charge

import org.springframework.data.jpa.repository.JpaRepository

interface ChargeRepository : JpaRepository<Charge, Long>
