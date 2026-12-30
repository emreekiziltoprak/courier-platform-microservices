package com.emrekiziltoprak.courier.notificationservice.messaging;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.event.CourierAssigned;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.notificationservice.entity.NotificationType;
import com.emrekiziltoprak.courier.notificationservice.service.NotificationService;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final EnvelopeReader envelopeReader;
    private final ProcessedMessages processedMessages;
    private final NotificationService notificationService;

    @KafkaListener(topics = {Topics.COURIER_EVENTS, Topics.DELIVERY_EVENTS, Topics.PAYMENT_EVENTS})
    @Transactional
    public void consume(ConsumerRecord<String, String> record) {
        Optional<Envelope<Message>> envelope = envelopeReader.readIfPresent(record.value());

        if (envelope.isEmpty()) return;
        if (!processedMessages.markProcessed(envelope.get().headers().messageId())) return;

        Message payload = envelope.get().payload();
        NotificationType type = switch (payload) {
            case CourierAssigned event -> NotificationType.COURIER_ASSIGNED;
            case PickedUp event -> NotificationType.PICKED_UP;
            case Delivered event -> NotificationType.DELIVERED;
            case PaymentAuthorizationFailed event -> NotificationType.PAYMENT_FAILED;
            default -> throw new IllegalStateException("Unexpected value: " + payload);
        };

        notificationService.send(envelope.get().headers().messageId(), payload.orderId(), type);
    }
}
