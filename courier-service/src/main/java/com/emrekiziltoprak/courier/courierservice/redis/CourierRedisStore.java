package com.emrekiziltoprak.courier.courierservice.redis;

import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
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
    private static final int SCAN_BATCH_SIZE = 500;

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

    //todo:: km based search + last available search
    public GeoResults<RedisGeoCommands.GeoLocation<String>> findNextAvailable(double longitude, double latitude, double radius) {
        GeoResults<RedisGeoCommands.GeoLocation<String>> locations = redis.opsForGeo()
                .search(CourierRedisKeys.GEO_AVAILABLE, GeoReference.fromCoordinate(longitude, latitude), new Distance(radius, Metrics.KILOMETERS),
                RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().sort(Sort.Direction.ASC).limit(100));
        return locations;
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

    public List<CourierRedisState> findAllStates() {
        List<String> keys;
        ScanOptions options = ScanOptions.scanOptions()
                .match(CourierRedisKeys.STATE_PATTERN)
                .count(SCAN_BATCH_SIZE)
                .build();

        try (Cursor<String> cursor = redis.scan(options)) {
            keys = cursor.stream().distinct().toList();
        }

        return redis.opsForValue().multiGet(keys).stream()
                .filter(Objects::nonNull)
                .map(json -> mapper.readValue(json, CourierRedisState.class))
                .toList();
    }

    /**
     * clean courier location and last seen before thresold
     * only removes GEO_AVAILABLE AND LAST_SEEN records, keeps offline couriers in STATE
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
