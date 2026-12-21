package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.contract.MessageTypeRegistry;
import com.emrekiziltoprak.courier.outbox.EnvelopeReader;
import com.emrekiziltoprak.courier.outbox.OutboxMessageFactory;
import com.emrekiziltoprak.courier.outbox.OutboxPort;
import com.emrekiziltoprak.courier.outbox.OutboxProcessor;
import com.emrekiziltoprak.courier.outbox.OutboxPublisher;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

@AutoConfiguration
@EnableScheduling
public class OutboxAutoConfiguration {

    @Bean
    public OutboxPort outboxPort(JdbcTemplate jdbcTemplate) {
        return new JdbcOutboxAdapter(jdbcTemplate);
    }

    @Bean
    public OutboxPublisher outboxPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        return new KafkaOutboxPublisher(kafkaTemplate);
    }

    @Bean
    public OutboxWriter outboxWriter(OutboxPort outboxPort, OutboxMessageFactory outboxMessageFactory, MicrometerTraceContextProvider micrometerTraceContextProvider) {
        return new OutboxWriter(outboxPort, outboxMessageFactory, Clock.systemUTC(), micrometerTraceContextProvider);
    }

    @Bean
    public OutboxMessageFactory outboxMessageFactory(ObjectMapper objectMapper,
                                                     @Value("${spring.application.name}") String source) {
        return new OutboxMessageFactory(objectMapper, source);
    }

    @Bean
    public MicrometerTraceContextProvider traceContextProvider(Tracer tracer, Propagator propagator){
            return new MicrometerTraceContextProvider(tracer, propagator);
    }

    @Bean
    @ConditionalOnBean(MessageTypeRegistry.class)
    public EnvelopeReader envelopeReader(ObjectMapper objectMapper, MessageTypeRegistry registry) {
        return new EnvelopeReader(objectMapper, registry);
    }

    @Bean
    public OutboxProcessor outboxProcessor(OutboxPort outboxPort, OutboxPublisher outboxPublisher) {
        return new OutboxProcessor(outboxPort, outboxPublisher, Clock.systemUTC());
    }

    @Bean
    public OutboxScheduler outboxScheduler(OutboxProcessor outboxProcessor) {
        return new OutboxScheduler(outboxProcessor);
    }
}
