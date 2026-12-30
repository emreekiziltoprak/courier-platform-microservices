package com.emrekiziltoprak.courier.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.consumer.group-id=dead-letter-test",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "messaging.retry.initial-interval-ms=20"
})
@EmbeddedKafka(partitions = 1)
class DeadLetterTopicTest {

    private static final int LAST_PARTITION = 2;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private Listeners listeners;

    @Test
    void retriesThenSendsToDeadLetterTopic() throws Exception {
        send("always-fails");

        assertThat(nextDeadLetter()).isEqualTo("always-fails");
        assertThat(listeners.attempts).containsEntry("always-fails", 4);
    }

    @Test
    void doesNotRetryAMessageThatCanNeverSucceed() throws Exception {
        send("invalid");

        assertThat(nextDeadLetter()).isEqualTo("invalid");
        assertThat(listeners.attempts).containsEntry("invalid", 1);
    }

    @Test
    void doesNotSendARecoveredMessageToDeadLetterTopic() throws Exception {
        send("fails-twice");

        assertThat(listeners.succeeded.poll(10, TimeUnit.SECONDS)).isEqualTo("fails-twice");
        assertThat(listeners.attempts).containsEntry("fails-twice", 3);
        assertThat(listeners.deadLetters).isEmpty();
    }

    private void send(String value) {
        kafkaTemplate.send("orders", LAST_PARTITION, "key", value);
    }

    private String nextDeadLetter() throws InterruptedException {
        return listeners.deadLetters.poll(10, TimeUnit.SECONDS);
    }

    static class Listeners {

        final Map<String, Integer> attempts = new ConcurrentHashMap<>();
        final BlockingQueue<String> succeeded = new LinkedBlockingQueue<>();
        final BlockingQueue<String> deadLetters = new LinkedBlockingQueue<>();

        @KafkaListener(topics = "orders")
        void onOrder(String value) {
            int attempt = attempts.merge(value, 1, Integer::sum);
            if (value.equals("invalid")) {
                throw new IllegalArgumentException("unsupported message");
            }
            if (value.equals("always-fails") || attempt < 3) {
                throw new IllegalStateException("temporary failure");
            }
            succeeded.add(value);
        }

        @KafkaListener(topics = "orders-dlt", groupId = "dead-letter-reader")
        void onDeadLetter(String value) {
            deadLetters.add(value);
        }
    }

    @Configuration
    @EnableAutoConfiguration
    static class TestApplication {

        @Bean
        Listeners listeners() {
            return new Listeners();
        }

        @Bean
        NewTopic orders() {
            return TopicBuilder.name("orders").partitions(LAST_PARTITION + 1).build();
        }

        @Bean
        NewTopic ordersDeadLetter() {
            return TopicBuilder.name("orders-dlt").partitions(1).build();
        }
    }
}
