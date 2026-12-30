package com.emrekiziltoprak.courier.orderservice.messaging;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.event.CourierAssigned;
import com.emrekiziltoprak.courier.contract.event.CourierReleased;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.delivery.DeliveryAssigned;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCancelled;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.contract.event.stock.StockReleased;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import com.emrekiziltoprak.courier.orderservice.service.OrderSagaService;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OrderCommandConsumer {

    private final EnvelopeReader envelopeReader;
    private final ProcessedMessages processedMessages;
    private final OrderSagaService saga;

    @KafkaListener(topics = Topics.DELIVERY_EVENTS)
    @Transactional
    public void consumeDeliveryEvents(ConsumerRecord<String, String> record) {
       Envelope<Message> envelope = envelopeReader.read(record.value());
       if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

       switch(envelope.payload()) {
           case DeliveryAssigned event -> {
               saga.onDeliveryAssigned(event);
           }
           case PickedUp event -> {
               saga.onPickedUp(event);
           }
           case Delivered event -> {
               saga.onDeliver(event);
           }
           default -> throw new IllegalStateException("Unexpected value: " + envelope.payload());
       }
    }

    @KafkaListener(topics = Topics.INVENTORY_EVENTS)
    @Transactional
    public void consume(ConsumerRecord<String, String> record) {
        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case StockReserved event -> saga.onStockReserved(event.orderId());
            case StockReleased event -> saga.onStockRelease(event.orderId());
            default -> throw new IllegalArgumentException("unsupported message type:" + envelope.headers().type());
        }
    }

    @KafkaListener(topics = Topics.PAYMENT_EVENTS)
    @Transactional
    public void consumePaymentEvents(ConsumerRecord<String, String> record) {
        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case PaymentAuthorized event -> saga.onPaymentAuthorized(event.orderId());
            case PaymentCaptured event -> saga.onPaymentCaptured(event.orderId());
            case PaymentCancelled event -> saga.onPaymentCancel(event.orderId());
            default -> throw new IllegalStateException("Unexpected value: " + envelope.payload());
        }
    }

    @KafkaListener(topics = Topics.COURIER_EVENTS)
    @Transactional
    public void consumeCourierEvents(ConsumerRecord<String, String> record) {
        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case CourierAssigned event -> saga.onCourierAssigned(event.orderId(), event.courierId());
            case CourierReleased event -> saga.onReleaseCourier(event.orderId());
            default -> throw new IllegalArgumentException("unsupported message type:" + envelope.headers().type());
    //todo releasestock, cancelpayment, releasecourier
        }
    }

}
