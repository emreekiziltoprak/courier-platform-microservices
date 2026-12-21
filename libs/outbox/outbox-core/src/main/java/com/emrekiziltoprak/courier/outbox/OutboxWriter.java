package com.emrekiziltoprak.courier.outbox;

import com.emrekiziltoprak.courier.contract.Message;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

public class OutboxWriter {

    private final OutboxPort port;
    private final OutboxMessageFactory messageFactory;
    private final Clock clock;
    private final TraceContextProvider contextProvider;

    public OutboxWriter(OutboxPort port, OutboxMessageFactory messageFactory, Clock clock, TraceContextProvider contextProvider) {
        this.port = Objects.requireNonNull(port);
        this.messageFactory = Objects.requireNonNull(messageFactory, "messageFactory cant be null");
        this.clock = Objects.requireNonNull(clock);
        this.contextProvider = Objects.requireNonNull(contextProvider, "contextProvider cant be null");
    }

        public void writeToDB(String aggregateType, String topic, Message message) {
            OutboxMessage outboxMessage = messageFactory.create(aggregateType, topic, message);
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
                    0, null,
                    outboxMessage.topic(),
                    contextProvider.currentTraceparent()
            );

            port.save(event);
        }
    }
