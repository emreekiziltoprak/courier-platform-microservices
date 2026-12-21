package com.emrekiziltoprak.courier.outbox.autoconfigure;

import com.emrekiziltoprak.courier.outbox.OutboxEvent;
import com.emrekiziltoprak.courier.outbox.OutboxPort;
import com.emrekiziltoprak.courier.outbox.OutboxStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class JdbcOutboxAdapter implements OutboxPort {

    private final JdbcTemplate jdbc;

    public JdbcOutboxAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(OutboxEvent e) {
        jdbc.update("""
                INSERT INTO outbox_event
                  (id, aggregate_type, aggregate_id, event_type, payload, status,
                   created_at, published_at, next_attempt_at, retry_count, last_error, topic, traceparent)
                VALUES (?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                e.id(), e.aggregateType(), e.aggregateId(), e.eventType(), e.payload(),
                e.status().name(), e.createdAt(), e.publishedAt(), e.nextAttemptAt(),
                e.retryCount(), e.lastError(), e.topic(), e.traceparent());
    }

    @Override
    public List<OutboxEvent> claimProcessableEvents(int limit, OffsetDateTime now) {
        return jdbc.query("""
            SELECT id, aggregate_type, aggregate_id, event_type, payload, status,
                   created_at, published_at, next_attempt_at, retry_count, last_error, topic, traceparent
            FROM outbox_event
            WHERE status = 'PENDING' AND next_attempt_at <= ?
            ORDER BY created_at
            LIMIT ?
            FOR UPDATE SKIP LOCKED
            """,
                (rs, rowNum) -> new OutboxEvent(
                        rs.getObject("id", UUID.class),
                        rs.getString("aggregate_type"),
                        rs.getString("aggregate_id"),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        OutboxStatus.valueOf(rs.getString("status")),
                        rs.getObject("created_at", OffsetDateTime.class),
                        rs.getObject("published_at", OffsetDateTime.class),
                        rs.getObject("next_attempt_at", OffsetDateTime.class),
                        rs.getInt("retry_count"),
                        rs.getString("last_error"),
                        rs.getString("topic"),
                rs.getString("traceparent")),
                now, limit);
    }

    @Override
    public int markAsSuccesful(UUID id) {
        return jdbc.update("""
                UPDATE outbox_event SET status = 'COMPLETED' WHERE id =?""", id);
    }

    @Override
    public int markAsFailed(UUID id, String message) {
        return jdbc.update("""
            UPDATE outbox_event
            SET last_error = ?, retry_count = retry_count + 1
            WHERE id = ?
            """, message, id);
    }

}
