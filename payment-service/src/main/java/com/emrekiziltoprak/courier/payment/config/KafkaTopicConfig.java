package com.emrekiziltoprak.courier.payment.config;

import com.emrekiziltoprak.courier.contract.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    @Bean
    public NewTopic paymentCommandsTopic(){
        return TopicBuilder.name(Topics.PAYMENT_COMMANDS)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic paymentEventsTopic(){
        return TopicBuilder.name(Topics.PAYMENT_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
 }
