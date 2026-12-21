package com.paulzzrx.notifications.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

// Polling is disabled so the test never tries to reach SQS.
@SpringBootTest(properties = "app.worker.polling-enabled=false")
@AutoConfigureMockMvc
class NotificationControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    NotificationRepository repository;

    @Test
    void listsProcessedNotifications() throws Exception {
        repository.save(new Notification("evt-api", 3L, "joao@example.com", "Hi Joao", new BigDecimal("42.00")));

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-api"))
                .andExpect(jsonPath("$[0].recipient").value("joao@example.com"));
    }
}
