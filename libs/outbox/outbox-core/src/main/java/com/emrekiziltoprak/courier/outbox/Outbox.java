package com.emrekiziltoprak.courier.outbox;

import com.emrekiziltoprak.courier.contract.Message;

import java.util.Objects;

public class Outbox {

    private final OutboxMessageFactory messageFactory;
    private final OutboxWriter writer;

    public Outbox(OutboxMessageFactory messageFactory, OutboxWriter writer) {
        this.messageFactory = Objects.requireNonNull(messageFactory, "messageFactory cant be null");
        this.writer = Objects.requireNonNull(writer, "writer cant be null");
    }

    public void enqueue(String aggregateType, String topic, Message message) {
        writer.writeToDB(messageFactory.create(aggregateType, topic, message));
    }
}
