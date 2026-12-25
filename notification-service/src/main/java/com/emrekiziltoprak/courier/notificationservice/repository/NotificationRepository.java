package com.emrekiziltoprak.courier.notificationservice.repository;

import com.emrekiziltoprak.courier.notificationservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    boolean existsByMessageId(UUID messageId);
}
