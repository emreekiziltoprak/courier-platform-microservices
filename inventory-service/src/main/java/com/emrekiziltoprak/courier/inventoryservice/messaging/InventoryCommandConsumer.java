package com.emrekiziltoprak.courier.inventoryservice.messaging;

import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.inventory.ReleaseStock;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.inventoryservice.service.InventoryService;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class InventoryCommandConsumer {

    private final EnvelopeReader envelopeReader;
    private final ProcessedMessages processedMessages;
    private final InventoryService inventoryService;

    @KafkaListener(topics = Topics.INVENTORY_COMMANDS)
    @Transactional
    public void consume(ConsumerRecord<String,String> record){

        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case ReserveStock command -> {
                 inventoryService.reserveStock(command);
            }
            case ReleaseStock command -> inventoryService.releaseStock(command);
            default -> throw new IllegalArgumentException("unsupported message type:" + envelope.headers().type());
        }
    }

}
