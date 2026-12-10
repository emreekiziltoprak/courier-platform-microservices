package com.emrekiziltoprak.courier.inventoryservice.messaging;

import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.inventoryservice.service.InventoryService;
import com.emrekiziltoprak.courier.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InventoryCommandConsumer {

    private final MessageTypeRegistry registry;
    private final ObjectMapper objectMapper;
    private final InventoryService inventoryService;

    @KafkaListener(topics = Topics.INVENTORY_COMMANDS)
    public void consume(ConsumerRecord<String,String> record){

        //read envelope
        JsonNode treeNode = objectMapper.readTree(record.value());
        JsonNode headersNode = treeNode.path("headers");
        JsonNode payloadNode = treeNode.path("payload");

        if (headersNode.isMissingNode() || payloadNode.isMissingNode()) {
            throw new IllegalArgumentException("Envelope must contain headers and payload");
        }

        //get message type in envelope
        String messageType = headersNode.path("type").asText(null);

        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException("Missing type in envelope headers");
        }

        //get the message type class
        Class<? extends Message> targetClass = registry.resolve(messageType);
        //map with class type to java object
        Message message = objectMapper.treeToValue(payloadNode, targetClass);

        switch (message) {
            case ReserveStock command -> {
                 inventoryService.reserveStock(command);
            }
            default -> throw new IllegalArgumentException("unsupported message type:" + messageType);
        }
    }

}
