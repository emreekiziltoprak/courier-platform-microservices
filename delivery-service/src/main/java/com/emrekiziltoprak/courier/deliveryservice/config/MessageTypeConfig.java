package com.emrekiziltoprak.courier.deliveryservice.config;

import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.command.delivery.AssignDelivery;
import com.emrekiziltoprak.courier.contract.command.delivery.CancelDelivery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MessageTypeConfig {

    @Bean
    public MessageTypeRegistry messageTypeRegistry() {
        List<Class<? extends Message>> messageClasses = List.of(
                AssignDelivery.class,
                CancelDelivery.class
        );

        return new MessageTypeRegistry(messageClasses);
    }
}
