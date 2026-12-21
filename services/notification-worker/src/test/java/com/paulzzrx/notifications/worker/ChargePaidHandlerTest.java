package com.paulzzrx.notifications.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.paulzzrx.notifications.notification.Notification;
import com.paulzzrx.notifications.notification.NotificationRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJson;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureJson
@Import(ChargePaidHandler.class)
class ChargePaidHandlerTest {

    @Autowired
    ChargePaidHandler handler;

    @Autowired
    NotificationRepository repository;

    static String event(String eventId) {
        return """
                {"eventId":"%s","type":"ChargePaid","chargeId":7,"customerName":"Maria Silva",
                 "customerEmail":"maria@example.com","amount":150.00,
                 "paidAt":"2026-12-20T12:00:00Z","receiptKey":"receipts/charge-7.txt"}
                """.formatted(eventId);
    }

    @Test
    void validEventSavesANotification() {
        handler.handle(event("evt-1"));

        Notification saved = repository.findAll().get(0);
        assertThat(saved.getEventId()).isEqualTo("evt-1");
        assertThat(saved.getChargeId()).isEqualTo(7L);
        assertThat(saved.getRecipient()).isEqualTo("maria@example.com");
        assertThat(saved.getAmount()).isEqualByComparingTo(new BigDecimal("150.00"));
        assertThat(saved.getMessage()).contains("Maria Silva", "#7");
    }

    @Test
    void duplicateEventIsIgnored() {
        handler.handle(event("evt-dup"));
        handler.handle(event("evt-dup"));

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void differentEventsAreBothSaved() {
        handler.handle(event("evt-a"));
        handler.handle(event("evt-b"));

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void invalidJsonThrows() {
        assertThatThrownBy(() -> handler.handle("not json"))
                .isInstanceOf(ChargePaidHandler.InvalidMessageException.class);
        assertThat(repository.count()).isZero();
    }

    @Test
    void eventWithoutEventIdThrows() {
        assertThatThrownBy(() -> handler.handle("{\"chargeId\":1,\"customerEmail\":\"a@b.com\"}"))
                .isInstanceOf(ChargePaidHandler.InvalidMessageException.class);
    }
}
