package com.emrekiziltoprak.courier.courierservice.redis;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;
import com.emrekiziltoprak.courier.courierservice.model.NearbyCourier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps live courier data in Redis: each courier's latest state, a geo index of
 * available couriers for nearby search, and a last-seen index to detect silent ones.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class CourierRedisStore {
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public void save(UUID courierId,
                     double lat,
                     double lon,
                     CourierStatus status,
                     double bearing,
                     double speed,
                     Instant now) {

        CourierRedisState state = new CourierRedisState(courierId, status, lat, lon, speed, bearing, now);
        saveCourierState(state);
        saveCourierLastSeen(state);
        saveCourierLocation(state);
    }

    private void saveCourierState(CourierRedisState state) {
        String key = CourierRedisKeys.stateKey(state.courierId());
        redis.opsForValue().set(key, mapper.writeValueAsString(state));
    }

    private void saveCourierLocation(CourierRedisState state) {
        String member = state.courierId().toString();

        if (state.status() != CourierStatus.AVAILABLE) {
            redis.opsForGeo().remove(CourierRedisKeys.GEO_AVAILABLE, member);
            return;
        }

        redis.opsForGeo().add(CourierRedisKeys.GEO_AVAILABLE, new Point(state.lon(), state.lat()), member);
    }

    private void saveCourierLastSeen(CourierRedisState state) {
        redis.opsForZSet().add(CourierRedisKeys.LAST_SEEN,
                state.courierId().toString(),
                state.updatedAt().toEpochMilli());
    }

    public List<NearbyCourier> findNearbyAvailable(Location center, double radiusKm, int limit) {
        Objects.requireNonNull(center, "center cant be null");
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redis.opsForGeo().search(
                CourierRedisKeys.GEO_AVAILABLE,
                GeoReference.fromCoordinate(center.longitude(), center.latitude()),
                new Distance(radiusKm, Metrics.KILOMETERS),
                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                        .includeDistance()
                        .includeCoordinates()
                        .sortAscending()
                        .limit(limit));

        if (results == null) {
            return List.of();
        }

        return results.getContent().stream()
                .map(result -> new NearbyCourier(
                        UUID.fromString(result.getContent().getName()),
                        result.getDistance().getValue(),
                        result.getContent().getPoint().getY(),
                        result.getContent().getPoint().getX()))
                .toList();
    }

    public Optional<Instant> findLastSeen(UUID courierId) {
        Objects.requireNonNull(courierId, "courierId cant be null");
        Double score = redis.opsForZSet().score(CourierRedisKeys.LAST_SEEN, courierId.toString());
        return Optional.ofNullable(score).map(millis -> Instant.ofEpochMilli(millis.longValue()));
    }

    public CourierRedisState getLocation(UUID courierId) {
        Objects.requireNonNull(courierId, "courierId cant be null");
        String key = CourierRedisKeys.stateKey(courierId);
        String jsonValue = redis.opsForValue().get(key);

        if (jsonValue == null) {
            return null;
        }

        return mapper.readValue(jsonValue, CourierRedisState.class);
    }

    /**
     * clean courier location and last seen before thresold
     * @param threshold
     * @return
     */
    public int removeSilentSince(Instant threshold) {
        Objects.requireNonNull(threshold, "threshold cant be null");
        Set<String> ids = redis.opsForZSet()
                .rangeByScore(CourierRedisKeys.LAST_SEEN, 0, threshold.toEpochMilli());

        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        redis.opsForGeo().remove(CourierRedisKeys.GEO_AVAILABLE, ids.toArray(String[]::new));
        redis.opsForZSet().remove(CourierRedisKeys.LAST_SEEN, ids.toArray());
        return ids.size();
    }
}
