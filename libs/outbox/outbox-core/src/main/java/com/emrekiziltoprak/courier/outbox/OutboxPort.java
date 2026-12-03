package com.emrekiziltoprak.courier.outbox;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxPort {
    /**
     * saves event to db
     * @param event
     */
    void save(OutboxEvent event);

    List<OutboxEvent> claimProcessableEvents(int limit, OffsetDateTime now);

    int markAsSuccesful(UUID id);

    int markAsFailed(UUID id, String message);
}
