package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.outbox.OutboxProcessor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/* calls OutboxProcess in a fixed scheduled way*/
public class OutboxScheduler {
    private final OutboxProcessor outboxProcessor;

    public OutboxScheduler(OutboxProcessor outboxProcessor) {
        this.outboxProcessor = outboxProcessor;
    }

    @Scheduled(fixedDelayString = "${outbox.relay.poll-interval-ms:1000}")
    @Transactional
    public void run() {
        //1: run process batch events
        outboxProcessor.processBatchEvents();

    }
}
