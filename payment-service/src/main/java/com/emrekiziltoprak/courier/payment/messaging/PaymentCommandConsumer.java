package com.emrekiziltoprak.courier.payment.messaging;

import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class PaymentCommandConsumer {

    private final MessageTypeRegistry registry;
    private final ObjectMapper objectMapper;
    private final PaymentService paymentService;

    @KafkaListener(topics = Topics.PAYMENT_COMMANDS)
    public void consume(ConsumerRecord<String,String> record){

        //read envelope
        JsonNode treeNode = objectMapper.readTree(record.value());
        JsonNode headersNode = treeNode.path("headers");
        JsonNode payloadNode = treeNode.path("payload");

        if (headersNode.isMissingNode() || payloadNode.isMissingNode()) {
            throw new IllegalArgumentException("Envelope must contain headers and payload");
        }

        //get message type in envelope
        String messageType = headersNode.path("type").asText(null);

        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException("Missing type in envelope headers");
        }

        //get the message type class
        Class<? extends Message> targetClass = registry.resolve(messageType);
        //map with class type to java object
        Message message = objectMapper.treeToValue(payloadNode, targetClass);

        switch (message) {
            case AuthorizePayment command -> {
                paymentService.authorizePayment(command);

            }
            case CapturePayment command -> paymentService.capturePayment(command);
                default -> throw new IllegalArgumentException("unsupported message type:" + messageType);
        }
    }

}
