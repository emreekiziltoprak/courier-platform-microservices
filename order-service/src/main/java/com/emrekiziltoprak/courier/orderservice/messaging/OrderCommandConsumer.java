package com.emrekiziltoprak.courier.orderservice.messaging;


import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.orderservice.service.OrderService;
import com.emrekiziltoprak.courier.outbox.*;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

import static com.emrekiziltoprak.courier.contract.Topics.PAYMENT_COMMANDS;

@Component
@RequiredArgsConstructor
public class OrderCommandConsumer {


    private final EnvelopeReader envelopeReader;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final OutboxWriter outboxWriter;

    @KafkaListener(topics = Topics.INVENTORY_EVENTS)
    public void consume(ConsumerRecord<String, String> record) {

        Envelope<Message> envelope = envelopeReader.read(record.value());

        switch (envelope.payload()) {
            case StockReserved cmd -> {
                Optional<Order> orderOpt = orderRepository.findById(cmd.orderId());

                if(orderOpt.isEmpty()) return;
                Order order = orderOpt.get();

                //TODO:: AuthorizePayment(amount)
                AuthorizePayment newCmd = new AuthorizePayment("", cmd.orderId(), order.getCustomerId(), order.getTotal());
                outboxWriter.writeToDB("Payment", PAYMENT_COMMANDS, newCmd);

            }
            default -> throw new IllegalArgumentException("unsupported message type:" + envelope.headers().type());
        }
    }

}
