package com.emrekiziltoprak.courier.courierservice.messaging;


import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
import com.emrekiziltoprak.courier.contract.command.courier.ReleaseCourier;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.courierservice.service.CourierService;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CourierCommandConsumer {

    private final MessageTypeRegistry registry;
    private final ObjectMapper objectMapper;
    private final CourierService courierService;
    private final EnvelopeReader envelopeReader;

    @KafkaListener(topics = Topics.COURIER_COMMANDS)
    public void consume(ConsumerRecord<String,String> record){

        Envelope<Message> envelope = envelopeReader.read(record.value());

        switch (envelope.payload()) {
            case AssignCourier command -> {
                //TODO:: assign courier to order and throw event CourierAssigned to order-service
                courierService.assign(command);
            }
            case ReleaseCourier command -> courierService.releaseCourier(command);
            default -> throw new IllegalStateException("Unexpected value: " + envelope.payload());
        }
    }

    @KafkaListener(topics = Topics.DELIVERY_EVENTS)
    public void consumeDeliveryEvents(ConsumerRecord<String,String> record){

        Optional<Envelope<Message>> envelope = envelopeReader.readIfPresent(record.value());


        if(envelope.isEmpty()) return;

        switch (envelope.get().payload()) {
            case Delivered command -> {
                //TODO:: assign courier to order and throw event CourierAssigned to order-service
                courierService.releaseCourier(command);
            }
            default -> throw new IllegalStateException("Unexpected value: " + envelope.get().payload());
        }
    }

}
