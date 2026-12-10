package com.emrekiziltoprak.courier.payment.messaging;

import com.emrekiziltoprak.courier.outbox.OutboxMessage;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {
    //TODO:: with using OutboxWriter write event to outbox package to be emitted
    private final OutboxWriter outboxWriter;

    public void publishEvent(OutboxMessage outboxMessage) {
        outboxWriter.writeToDB(outboxMessage);
        //outboxscheduler will take after
    }

}
