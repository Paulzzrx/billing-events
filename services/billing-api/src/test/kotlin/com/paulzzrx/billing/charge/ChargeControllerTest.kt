package com.paulzzrx.billing.charge

import com.fasterxml.jackson.databind.ObjectMapper
import com.paulzzrx.billing.messaging.EventPublisher
import com.paulzzrx.billing.messaging.InMemoryEventPublisher
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import kotlin.test.assertEquals

/**
 * HTTP layer tests with MockMvc. The "local" profile swaps S3/SQS for in-memory fakes,
 * so no Docker or LocalStack is needed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ChargeControllerTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var objectMapper: ObjectMapper
    @Autowired lateinit var eventPublisher: EventPublisher

    private fun body(
        document: String = "12345678000199",
        amount: String = "250.00",
        dueDate: LocalDate = LocalDate.now().plusDays(5),
    ) = """
        {
          "customerName": "Acme Ltda",
          "customerEmail": "finance@acme.example",
          "document": "$document",
          "amount": $amount,
          "dueDate": "$dueDate"
        }
    """.trimIndent()

    private fun createCharge(): Long {
        val json = mockMvc.post("/charges") {
            contentType = MediaType.APPLICATION_JSON
            content = body()
        }.andReturn().response.contentAsString
        return objectMapper.readTree(json)["id"].asLong()
    }

    @Test
    fun `POST charges returns 201 with Location and PENDING status`() {
        mockMvc.post("/charges") {
            contentType = MediaType.APPLICATION_JSON
            content = body()
        }.andExpect {
            status { isCreated() }
            header { exists("Location") }
            jsonPath("$.status") { value("PENDING") }
            jsonPath("$.amount") { value(250.00) }
        }
    }

    @Test
    fun `POST charges with invalid document returns 400 with field errors`() {
        mockMvc.post("/charges") {
            contentType = MediaType.APPLICATION_JSON
            content = body(document = "123")
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors.document") { exists() }
        }
    }

    @Test
    fun `POST charges with zero amount returns 400`() {
        mockMvc.post("/charges") {
            contentType = MediaType.APPLICATION_JSON
            content = body(amount = "0")
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors.amount") { exists() }
        }
    }

    @Test
    fun `POST charges with a due date in the past returns 400`() {
        mockMvc.post("/charges") {
            contentType = MediaType.APPLICATION_JSON
            content = body(dueDate = LocalDate.now().minusDays(1))
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors.dueDate") { exists() }
        }
    }

    @Test
    fun `GET unknown charge returns 404`() {
        mockMvc.get("/charges/424242").andExpect {
            status { isNotFound() }
            jsonPath("$.detail") { value("Charge 424242 not found") }
        }
    }

    @Test
    fun `paying twice returns the same PAID charge and publishes a single event`() {
        val id = createCharge()
        val publisher = eventPublisher as InMemoryEventPublisher
        val eventsBefore = publisher.events.size

        val first = mockMvc.post("/charges/$id/pay").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("PAID") }
        }.andReturn().response.contentAsString
        val second = mockMvc.post("/charges/$id/pay").andExpect {
            status { isOk() }
        }.andReturn().response.contentAsString

        assertEquals(objectMapper.readTree(first)["paidAt"], objectMapper.readTree(second)["paidAt"])
        assertEquals(eventsBefore + 1, publisher.events.size)
    }

    @Test
    fun `paying a canceled charge returns 409`() {
        val id = createCharge()
        mockMvc.post("/charges/$id/cancel").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("CANCELED") }
        }

        mockMvc.post("/charges/$id/pay").andExpect {
            status { isConflict() }
        }
    }

    @Test
    fun `GET charges lists created charges`() {
        createCharge()

        mockMvc.get("/charges").andExpect {
            status { isOk() }
            jsonPath("$[0].id") { exists() }
        }
    }
}
