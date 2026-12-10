package com.emrekiziltoprak.courier.orderservice.messaging;


import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.orderservice.service.OrderService;
import com.emrekiziltoprak.courier.outbox.*;
import com.emrekiziltoprak.courier.outbox.autoconfigure.KafkaOutboxPublisher;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static com.emrekiziltoprak.courier.contract.Topics.PAYMENT_COMMANDS;

@Component
@RequiredArgsConstructor
public class OrderCommandConsumer {


    private final MessageTypeRegistry registry;
    private final ObjectMapper objectMapper;
    private final OrderService orderService;
    private final KafkaOutboxPublisher kafkaOutboxPublisher;
    private final OutboxMessageFactory outboxMessageFactory;
    private final OrderRepository orderRepository;
    private final OutboxWriter outboxWriter;

    @KafkaListener(topics = Topics.INVENTORY_EVENTS)
    public void consume(ConsumerRecord<String, String> record) {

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
            case StockReserved cmd -> {
                Optional<Order> orderOpt = orderRepository.findById(cmd.orderId());

                if(orderOpt.isEmpty()) return;
                Order order = orderOpt.get();

                //TODO:: AuthorizePayment(amount)
                AuthorizePayment newCmd = new AuthorizePayment("", cmd.orderId(), order.getCustomerId(), order.getTotal());
                OutboxMessage outboxMessage = outboxMessageFactory.create("Payment",PAYMENT_COMMANDS, newCmd);
                outboxWriter.writeToDB(outboxMessage);

            }
            default -> throw new IllegalArgumentException("unsupported message type:" + messageType);
        }
    }

}
