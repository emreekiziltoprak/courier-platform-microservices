package com.emrekiziltoprak.courier.orderservice.config;


import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.CourierAssigned;
import com.emrekiziltoprak.courier.contract.event.CourierReleased;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.delivery.DeliveryAssigned;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentAuthorized;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCancelled;
import com.emrekiziltoprak.courier.contract.event.payment.PaymentCaptured;
import com.emrekiziltoprak.courier.contract.event.stock.OutOfStock;
import com.emrekiziltoprak.courier.contract.event.stock.StockReleased;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class MessageTypeConfig {

    @Bean
    public MessageTypeRegistry messageTypeRegistry() {
        List<Class<? extends Message>> messageClasses = List.of(
                StockReserved.class,
                PaymentAuthorized.class,
                PaymentCaptured.class,
                CourierAssigned.class,
                DeliveryAssigned.class,
                PickedUp.class,
                OutOfStock.class,
                Delivered.class,
                StockReleased.class,
                PaymentCancelled.class,
                CourierReleased.class
        );

        return new MessageTypeRegistry(messageClasses);
    }
}
