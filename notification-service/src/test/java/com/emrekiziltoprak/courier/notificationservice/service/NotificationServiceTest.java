package com.emrekiziltoprak.courier.notificationservice.service;

import com.emrekiziltoprak.courier.notificationservice.entity.Notification;
import com.emrekiziltoprak.courier.notificationservice.entity.NotificationType;
import com.emrekiziltoprak.courier.notificationservice.repository.NotificationRepository;
import com.emrekiziltoprak.courier.notificationservice.sender.NotificationSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;
    @Mock
    private NotificationSender sender;
    @InjectMocks
    private NotificationService notificationService;

    private final UUID messageId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();

    @Test
    void shouldStoreAndSendTheNotification() {
        when(repository.existsByMessageId(messageId)).thenReturn(false);

        notificationService.send(messageId, orderId, NotificationType.DELIVERED);

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getMessageId()).isEqualTo(messageId);
        assertThat(saved.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(saved.getValue().getType()).isEqualTo(NotificationType.DELIVERED);
        verify(sender).send(orderId, NotificationType.DELIVERED.getMessage());
    }

    @Test
    void shouldNotSendAgainWhenTheMessageIsRedelivered() {
        when(repository.existsByMessageId(messageId)).thenReturn(true);

        notificationService.send(messageId, orderId, NotificationType.DELIVERED);

        verify(repository, never()).save(any());
        verifyNoInteractions(sender);
    }
}
