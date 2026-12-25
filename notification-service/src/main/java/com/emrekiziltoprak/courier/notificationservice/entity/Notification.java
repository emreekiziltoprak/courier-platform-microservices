package com.emrekiziltoprak.courier.notificationservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    private UUID id;

    @Column(name = "message_id", nullable = false, unique = true, updatable = false)
    private UUID messageId;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private NotificationType type;

    @Column(name = "sent_at", nullable = false, updatable = false)
    private Instant sentAt;

    private Notification(UUID messageId, UUID orderId, NotificationType type, Instant sentAt) {
        this.id = UUID.randomUUID();
        this.messageId = Objects.requireNonNull(messageId, "messageId cant be null");
        this.orderId = Objects.requireNonNull(orderId, "orderId cant be null");
        this.type = Objects.requireNonNull(type, "type cant be null");
        this.sentAt = Objects.requireNonNull(sentAt, "sentAt cant be null");
    }

    public static Notification sent(UUID messageId, UUID orderId, NotificationType type) {
        return new Notification(messageId, orderId, type, Instant.now());
    }
}
