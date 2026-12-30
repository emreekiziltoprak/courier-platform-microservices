package com.emrekiziltoprak.courier.payment.messaging;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.Message;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import com.emrekiziltoprak.courier.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PaymentCommandConsumer {

    private final EnvelopeReader envelopeReader;
    private final ProcessedMessages processedMessages;
    private final PaymentService paymentService;

    @KafkaListener(topics = Topics.PAYMENT_COMMANDS)
    @Transactional
    public void consume(ConsumerRecord<String,String> record){

        Envelope<Message> envelope = envelopeReader.read(record.value());
        if (!processedMessages.markProcessed(envelope.headers().messageId())) return;

        switch (envelope.payload()) {
            case AuthorizePayment command -> {
                paymentService.authorizePayment(command);

            }
            case CapturePayment command -> paymentService.capturePayment(command);
            case CancelPayment command -> paymentService.cancelPayment(command);
                default -> throw new IllegalArgumentException("unsupported message type:" + envelope.headers().type());
        }
    }

}
