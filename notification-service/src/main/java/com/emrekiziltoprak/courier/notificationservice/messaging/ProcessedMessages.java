package com.emrekiziltoprak.courier.notificationservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessedMessages {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean markProcessed(UUID messageId) {
        int inserted = jdbcTemplate.update(
                "INSERT INTO processed_messages (message_id) VALUES (?) ON CONFLICT (message_id) DO NOTHING",
                messageId);

        if (inserted == 0) {
            log.info("Message {} was already processed, skipping", messageId);
        }
        return inserted == 1;
    }
}
