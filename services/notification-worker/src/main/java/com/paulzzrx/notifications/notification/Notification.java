package com.paulzzrx.notifications.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** One "e-mail" we sent because a charge was paid. */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique: the same event can arrive twice (SQS is "at least once"), we save it only once.
    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private Long chargeId;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private Instant sentAt;

    protected Notification() {
        // required by JPA
    }

    public Notification(String eventId, Long chargeId, String recipient, String message, BigDecimal amount) {
        this.eventId = eventId;
        this.chargeId = chargeId;
        this.recipient = recipient;
        this.message = message;
        this.amount = amount;
        this.sentAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public Long getChargeId() { return chargeId; }
    public String getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public BigDecimal getAmount() { return amount; }
    public Instant getSentAt() { return sentAt; }
}
