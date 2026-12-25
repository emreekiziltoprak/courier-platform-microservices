package com.emrekiziltoprak.courier.notificationservice.sender;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
public class LoggingNotificationSender implements NotificationSender {

    @Override
    public void send(UUID orderId, String message) {
        log.info("Notification for order {}: {}", orderId, message);
    }
}
