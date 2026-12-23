package com.emrekiziltoprak.courier.outbox;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.Optional;

public class EnvelopeReader {

    private final ObjectMapper objectMapper;
    private final MessageTypeRegistry registry;

    public EnvelopeReader(ObjectMapper objectMapper, MessageTypeRegistry registry) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper cant be null");
        this.registry = Objects.requireNonNull(registry, "registry cant be null");
    }

    public Envelope<Message> read(String rawEnvelope) {
        Objects.requireNonNull(rawEnvelope, "rawEnvelope cant be null");

        JsonNode root = objectMapper.readTree(rawEnvelope);
        JsonNode headersNode = root.path("headers");
        JsonNode payloadNode = root.path("payload");

        if (headersNode.isMissingNode() || payloadNode.isMissingNode()) {
            throw new IllegalArgumentException("Envelope must contain headers and payload");
        }

        MessageHeaders headers = objectMapper.treeToValue(headersNode, MessageHeaders.class);
        Message payload = objectMapper.treeToValue(payloadNode, registry.resolve(headers.type()));
        return new Envelope<>(headers, payload);
    }

    public Optional<Envelope<Message>> readIfPresent(String rawEnvelope) {
        Objects.requireNonNull(rawEnvelope, "rawEnvelope cant be null");

        JsonNode root = objectMapper.readTree(rawEnvelope);
        JsonNode headersNode = root.path("headers");
        JsonNode payloadNode = root.path("payload");

        if (headersNode.isMissingNode() || payloadNode.isMissingNode()) {
            throw new IllegalArgumentException("Envelope must contain headers and payload");
        }

        MessageHeaders headers = objectMapper.treeToValue(headersNode, MessageHeaders.class);
        if(registry.find(headers.type()).isEmpty()) {
            return Optional.empty();
        }

        Message payload = objectMapper.treeToValue(payloadNode, registry.resolve(headers.type()));
        return Optional.of(new Envelope<>(headers, payload));
    }
}
