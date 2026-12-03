package com.emrekiziltoprak.courier.outbox;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class OutboxWriter {

    private final OutboxPort port;
    private final Clock clock;

    public OutboxWriter(OutboxPort port, Clock clock) {
        this.port = Objects.requireNonNull(port);
        this.clock = Objects.requireNonNull(clock);
    }

        public void writeToDB(OutboxMessage outboxMessage) {
            OffsetDateTime time = OffsetDateTime.now(clock);

            OutboxEvent event = new OutboxEvent(
                    UUID.randomUUID(),
                    outboxMessage.aggregateType(),
                    outboxMessage.aggregateId(),
                    outboxMessage.eventType(),
                    outboxMessage.payload(),
                    OutboxStatus.PENDING,
                    time,
                    null,
                    time,
                    0, null
            );

            port.save(event);
        }
    }
