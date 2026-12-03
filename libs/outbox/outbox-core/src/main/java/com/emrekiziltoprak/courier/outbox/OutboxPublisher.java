package com.emrekiziltoprak.courier.outbox;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

public interface OutboxPublisher {

    /**
     * sends event to the message system and waits until state is act
     * if send is failure then must throw an exception
     * @param event
     */
    void publishOutboxEvent(OutboxEvent event);
}
