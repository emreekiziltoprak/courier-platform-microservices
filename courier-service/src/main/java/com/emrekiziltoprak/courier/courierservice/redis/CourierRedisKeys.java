package com.emrekiziltoprak.courier.courierservice.redis;

import java.util.UUID;

/**
 * Central place for the Redis key names of live courier data.
 */
public final class CourierRedisKeys {

    public static final String GEO_AVAILABLE = "couriers:geo";
    public static final String LAST_SEEN = "couriers:last_seen";
    private static final String STATE_PREFIX = "courier:state:";

    public static final String FIELD_STATUS = "status";
    public static final String FIELD_LAT = "lat";
    public static final String FIELD_LON = "lon";
    public static final String FIELD_SPEED = "speed";
    public static final String FIELD_BEARING = "bearing";
    public static final String FIELD_UPDATED_AT = "updatedAt";

    private CourierRedisKeys() {
    }

    public static String stateKey(UUID courierId) {
        return STATE_PREFIX + courierId;
    }

    public static String stateKey(String courierId) {
        return STATE_PREFIX + courierId;
    }
}