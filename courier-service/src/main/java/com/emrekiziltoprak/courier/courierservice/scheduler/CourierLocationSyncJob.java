package com.emrekiziltoprak.courier.courierservice.scheduler;

import com.emrekiziltoprak.courier.courierservice.redis.CourierRedisStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Periodically drops couriers that stopped reporting from the Redis indexes,
 * so they are no longer offered as nearby candidates.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CourierLocationSyncJob {

    private static final Duration SILENCE_LIMIT = Duration.ofMinutes(2);

    private final CourierRedisStore store;

    @Scheduled(fixedDelayString = "${courier.location.cleanup-interval-ms:30000}")
    public void removeSilentCouriers() {
        int removed = store.removeSilentSince(Instant.now().minus(SILENCE_LIMIT));

        if (removed > 0) {
            log.info("Removed {} silent couriers", removed);
        }
    }
}
