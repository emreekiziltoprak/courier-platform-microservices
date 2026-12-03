package com.emrekiziltoprak.courier.outbox;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

public class OutboxProcessor {
    private static final System.Logger log = System.getLogger(OutboxProcessor.class.getName());

    private final OutboxPort outboxPort;
    private final OutboxPublisher outboxPublisher;
    private final Clock clock;
    private final int batchSize;

    public OutboxProcessor(OutboxPort outboxPort, OutboxPublisher outboxPublisher, Clock clock) {
        this.outboxPort = outboxPort;
        this.outboxPublisher = outboxPublisher;
        this.clock = clock;
        this.batchSize = 100;
    }

    public void processBatchEvents() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        //uses FOR UPDATE SKIP LOCKED
        List<OutboxEvent> events = outboxPort.claimProcessableEvents(batchSize, now);
        publishEvents(events);
    }

    private void publishEvents(List<OutboxEvent> eventsToPublish) {

        for (OutboxEvent event : eventsToPublish) {
            try {
                //should keep the lock until marked as succesful
                //so a transaction ashould be used
                outboxPublisher.publishOutboxEvent(event);
                int updateResult = outboxPort.markAsSuccesful(event.id());

                if (updateResult != 1) {
                    log.log(System.Logger.Level.WARNING,
                            "Outbox event {0} marked published but {1} rows updated", event.id(), updateResult);
                }
            } catch (Exception e) {
                outboxPort.markAsFailed(event.id(), e.getMessage());
            }
        }
    }
}