package com.emrekiziltoprak.courier.notificationservice.service;

import com.emrekiziltoprak.courier.notificationservice.entity.Notification;
import com.emrekiziltoprak.courier.notificationservice.entity.NotificationType;
import com.emrekiziltoprak.courier.notificationservice.repository.NotificationRepository;
import com.emrekiziltoprak.courier.notificationservice.sender.NotificationSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationSender sender;

    @Transactional
    public void send(UUID messageId, UUID orderId, NotificationType type) {
        Objects.requireNonNull(messageId, "messageId cant be null");
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(type, "type cant be null");

        if (repository.existsByMessageId(messageId)) {
            log.debug("Message {} was already handled, skipping", messageId);
            return;
        }

        repository.save(Notification.sent(messageId, orderId, type));
        sender.send(orderId, type.getMessage());
    }
}
