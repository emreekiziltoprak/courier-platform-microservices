package com.emrekiziltoprak.courier.courierservice.model;

import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.contract.geo.Location;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Table(name = "courier")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Courier {

    private static final int MAX_TEXT_LENGTH = 255;
    private static final Pattern E164_PHONE = Pattern.compile("^\\+[1-9]\\d{7,14}$");
    private static final Duration LOCATION_FRESHNESS = Duration.ofMinutes(2);
    private static final Duration MAX_CLOCK_SKEW = Duration.ofSeconds(30);

    @Id
    private UUID id;

    @Column(name = "courier_name", nullable = false)
    private String name;

    @Column(name = "courier_surname", nullable = false)
    private String surname;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CourierStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 30)
    private VehicleType vehicleType;

    @Column(name = "phone_number", nullable = false, unique = true)
    private String phoneNumber;

    @Column(name = "current_lat", nullable = false)
    private double currentLat;

    @Column(name = "current_lon", nullable = false)
    private double currentLon;

    @Column(name = "location_updated_at", nullable = false)
    private Instant locationUpdatedAt;

    @Column(nullable = false)
    private double speed;

    @Column(nullable = false)
    private double bearing;

    @Column(name = "order_id")
    private UUID orderId;


    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Courier(String name, String surname, VehicleType vehicleType, String phoneNumber, Instant now) {
        this.id = UUID.randomUUID();
        this.name = requireText(name, "name");
        this.surname = requireText(surname, "surname");
        this.vehicleType = Objects.requireNonNull(vehicleType, "vehicleType cant be null");
        this.phoneNumber = requirePhone(phoneNumber);
        this.status = CourierStatus.OFFLINE;
        this.locationUpdatedAt = now;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Courier register(String name, String surname, VehicleType vehicleType, String phoneNumber) {
        return new Courier(name, surname, vehicleType, phoneNumber, Instant.now());
    }

    public static Instant oldestFreshLocation(Instant now) {
        Objects.requireNonNull(now, "now cant be null");
        return now.minus(LOCATION_FRESHNESS);
    }

    public TransitionResult goOnline(Location location) {
        Objects.requireNonNull(location, "location cant be null");
        if (status != CourierStatus.OFFLINE) {
            return new TransitionResult.Idempotent();
        }
        applyLocation(location, 0.0, this.bearing, Instant.now());
        transitionTo(CourierStatus.AVAILABLE);
        return new TransitionResult.Applied();
    }

    public TransitionResult goOffline() {
        if (status == CourierStatus.OFFLINE) {
            return new TransitionResult.Idempotent();
        }
        if (status == CourierStatus.BUSY) {
            return new TransitionResult.Conflict(List.of(
                    "cannot go offline while delivering order " + orderId));
        }
        transitionTo(CourierStatus.OFFLINE);
        return new TransitionResult.Applied();
    }

    public TransitionResult updateLocation(Location location, double speed, double bearing, Instant reportedAt) {
        Objects.requireNonNull(location, "location cant be null");
        Objects.requireNonNull(reportedAt, "reportedAt cant be null");
        if (!Double.isFinite(speed) || speed < 0) {
            throw new IllegalArgumentException("speed must be zero or positive, was " + speed);
        }
        if (!Double.isFinite(bearing) || bearing < 0 || bearing >= 360) {
            throw new IllegalArgumentException("bearing must be in [0, 360), was " + bearing);
        }
        if (status == CourierStatus.OFFLINE) {
            return stale("location update");
        }
        Instant now = Instant.now();
        if (reportedAt.isAfter(now.plus(MAX_CLOCK_SKEW))) {
            return new TransitionResult.Conflict(List.of(
                    "reportedAt " + reportedAt + " is in the future, now is " + now));
        }
        if (reportedAt.isBefore(locationUpdatedAt)) {
            return new TransitionResult.Stale(
                    "location reported at " + reportedAt + " is older than current " + locationUpdatedAt);
        }
        if (reportedAt.equals(locationUpdatedAt)) {
            if (getLocation().equals(location)) {
                return new TransitionResult.Idempotent();
            }
            return new TransitionResult.Conflict(List.of(
                    "different location reported for the same instant " + reportedAt));
        }
        applyLocation(location, speed, bearing, reportedAt);
        this.updatedAt = now;
        return new TransitionResult.Applied();
    }

    public TransitionResult assignTo(UUID orderId, Instant now) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(now, "now cant be null");
        Objects.requireNonNull(now, "pickup location cant be null");

        if (status == CourierStatus.BUSY) {
            if (orderId.equals(orderId)) {
                return new TransitionResult.Idempotent();
            }
            return new TransitionResult.Conflict(List.of(
                    "courier is already busy with order " + orderId));
        }
        if (status == CourierStatus.OFFLINE) {
            return new TransitionResult.Conflict(List.of("courier is offline"));
        }
        if (!hasFreshLocation(now)) {
            return new TransitionResult.Conflict(List.of(
                    "courier location is stale, last update at " + locationUpdatedAt));
        }
        this.orderId = orderId;

        transitionTo(CourierStatus.BUSY);
        return new TransitionResult.Applied();
    }

    public TransitionResult release(UUID orderId) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        if (status != CourierStatus.BUSY) {
            return new TransitionResult.Idempotent();
        }
        if (!orderId.equals(orderId)) {
            return new TransitionResult.Conflict(List.of(
                    "courier is busy with order " + orderId + ", not " + orderId));
        }
        this.orderId = null;
        transitionTo(CourierStatus.AVAILABLE);
        return new TransitionResult.Applied();
    }

    public boolean hasFreshLocation(Instant now) {
        Objects.requireNonNull(now, "now cant be null");
        return !locationUpdatedAt.plus(LOCATION_FRESHNESS).isBefore(now);
    }

    public Location getLocation() {
        return new Location(currentLat, currentLon);
    }

    private void applyLocation(Location location, double speed, double bearing, Instant reportedAt) {
        this.currentLat = location.latitude();
        this.currentLon = location.longitude();
        this.speed = speed;
        this.bearing = bearing;
        this.locationUpdatedAt = reportedAt;
    }

    private TransitionResult stale(String transition) {
        return new TransitionResult.Stale(transition + " would regress from " + status);
    }

    private void transitionTo(CourierStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " cant be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " cant be blank");
        }
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException(field + " cant be longer than " + MAX_TEXT_LENGTH);
        }
        return trimmed;
    }

    private static String requirePhone(String value) {
        Objects.requireNonNull(value, "phoneNumber cant be null");
        String trimmed = value.trim();
        if (!E164_PHONE.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("phoneNumber must be in E.164 format, was " + trimmed);
        }
        return trimmed;
    }
}
