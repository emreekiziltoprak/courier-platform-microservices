package com.emrekiziltoprak.courier.orderservice.messaging;


import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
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


    private final EnvelopeReader envelopeReader;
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

    @KafkaListener(topics = Topics.PAYMENT_EVENTS)
    public void consumePaymentEvents(ConsumerRecord<String, String> record)
    {
        Envelope<Message> envelope = envelopeReader.read(record.value());

        switch (envelope.payload()) {
            case PaymentAuthorized cmd -> {
                Optional<Order> order = orderRepository.findById(cmd.orderId());
                //TODO:: if payment is authorized then, assign couirer
                AssignCourier outboxCmd = new AssignCourier(order.get().getId(), order.get().getPickup(),
                        order.get().getDropoff());

                outboxWriter.writeToDB("Courier", Topics.COURIER_COMMANDS, outboxCmd);
            }
            default -> throw new IllegalStateException("Unexpected value: " + envelope.payload());
        }

    }

}
