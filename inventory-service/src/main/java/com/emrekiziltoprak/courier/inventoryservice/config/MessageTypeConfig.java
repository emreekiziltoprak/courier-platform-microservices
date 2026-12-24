package com.emrekiziltoprak.courier.inventoryservice.config;

import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.command.inventory.ReleaseStock;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MessageTypeConfig {

    @Bean
    public MessageTypeRegistry messageTypeRegistry() {
        List<Class<? extends Message>> messageClasses = List.of(
                ReserveStock.class,
                ReleaseStock.class
        );

        return new MessageTypeRegistry(messageClasses);
    }
}
