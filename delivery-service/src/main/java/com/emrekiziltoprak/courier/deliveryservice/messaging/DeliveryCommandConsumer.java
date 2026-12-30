package com.emrekiziltoprak.courier.deliveryservice.messaging;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.delivery.AssignDelivery;
import com.emrekiziltoprak.courier.contract.command.delivery.CancelDelivery;
import com.emrekiziltoprak.courier.deliveryservice.service.DeliveryService;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeliveryCommandConsumer {

    private final EnvelopeReader envelopeReader;
    private final ProcessedMessages processedMessages;
    private final DeliveryService deliveryService;

    @KafkaListener(topics = Topics.DELIVERY_COMMANDS)
    @Transactional
    public void consume(ConsumerRecord<String, String> record) {
        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case AssignDelivery command -> deliveryService.assign(command);
            case CancelDelivery command -> deliveryService.cancel(command);
            default -> throw new IllegalStateException("Unexpected value: " + envelope.payload());
        }
    }
}
