package com.paulzzrx.notifications.worker;

import static org.assertj.core.api.Assertions.assertThat;

import com.paulzzrx.notifications.config.AwsProperties;
import com.paulzzrx.notifications.notification.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJson;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

/** Poller + real handler + H2, with a fake SqsClient instead of LocalStack. */
@DataJpaTest
@AutoConfigureJson
@Import(ChargePaidHandler.class)
class ChargePaidPollerTest {

    @Autowired
    ChargePaidHandler handler;

    @Autowired
    NotificationRepository repository;

    FakeSqsClient sqs;
    ChargePaidPoller poller;

    @BeforeEach
    void setUp() {
        sqs = new FakeSqsClient();
        AwsProperties props = new AwsProperties("us-east-1", null, "test", "test", "charge-paid");
        poller = new ChargePaidPoller(sqs, handler, props);
    }

    @Test
    void successfulMessageIsDeleted() {
        sqs.addMessage("m1", ChargePaidHandlerTest.event("evt-ok"));

        int processed = poller.pollOnce();

        assertThat(processed).isEqualTo(1);
        assertThat(sqs.deletedReceiptHandles).containsExactly("handle-m1");
        assertThat(repository.existsByEventId("evt-ok")).isTrue();
    }

    @Test
    void failedMessageIsNotDeletedSoSqsCanRetryAndThenSendToDlq() {
        sqs.addMessage("bad", "this is not json");

        int processed = poller.pollOnce();

        assertThat(processed).isZero();
        assertThat(sqs.deletedReceiptHandles).isEmpty();
    }

    @Test
    void duplicateMessageIsDeletedButSavedOnlyOnce() {
        sqs.addMessage("m1", ChargePaidHandlerTest.event("evt-same"));
        sqs.addMessage("m2", ChargePaidHandlerTest.event("evt-same"));

        poller.pollOnce();

        assertThat(sqs.deletedReceiptHandles).containsExactly("handle-m1", "handle-m2");
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void oneBadMessageDoesNotBlockTheOthers() {
        sqs.addMessage("bad", "{oops");
        sqs.addMessage("good", ChargePaidHandlerTest.event("evt-good"));

        int processed = poller.pollOnce();

        assertThat(processed).isEqualTo(1);
        assertThat(sqs.deletedReceiptHandles).containsExactly("handle-good");
    }
}
