package com.emrekiziltoprak.courier.notificationservice.sender;

import java.util.UUID;

public interface NotificationSender {

    void send(UUID orderId, String message);
}
