package com.emrekiziltoprak.courier.notificationservice.config;

import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.event.CourierAssigned;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorizationFailed;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Configuration
public class MessageTypeConfig {

    @Bean
    public MessageTypeRegistry messageTypeRegistry() {
        List<Class<? extends Message>> messageClasses = List.of(
                CourierAssigned.class,
                PickedUp.class,
                Delivered.class,
                PaymentAuthorizationFailed.class
        );

        return new MessageTypeRegistry(messageClasses);
    }

    @Bean
    public EnvelopeReader envelopeReader(ObjectMapper objectMapper, MessageTypeRegistry registry) {
        return new EnvelopeReader(objectMapper, registry);
    }
}
