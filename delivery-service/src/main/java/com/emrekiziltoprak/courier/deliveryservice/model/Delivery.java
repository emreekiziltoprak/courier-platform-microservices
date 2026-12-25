package com.emrekiziltoprak.courier.deliveryservice.model;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.domain.TransitionResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "delivery")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Delivery {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true, updatable = false)
    private UUID orderId;

    @Column(name = "courier_id", nullable = false, updatable = false)
    private UUID courierId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryStatus status;

    @Column(name = "pickup_lat", nullable = false, updatable = false)
    private double pickupLat;

    @Column(name = "pickup_lon", nullable = false, updatable = false)
    private double pickupLon;

    @Column(name = "dropoff_lat", nullable = false, updatable = false)
    private double dropoffLat;

    @Column(name = "dropoff_lon", nullable = false, updatable = false)
    private double dropoffLon;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Delivery(UUID orderId, UUID courierId, Location pickup, Location dropoff, Instant now) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(pickup, "pickup cant be null");
        Objects.requireNonNull(dropoff, "dropoff cant be null");
        this.id = UUID.randomUUID();
        this.orderId = orderId;
        this.courierId = courierId;
        this.pickupLat = pickup.latitude();
        this.pickupLon = pickup.longitude();
        this.dropoffLat = dropoff.latitude();
        this.dropoffLon = dropoff.longitude();
        this.status = DeliveryStatus.ASSIGNED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Delivery assign(UUID orderId, UUID courierId, Location pickup, Location dropoff) {
        return new Delivery(orderId, courierId, pickup, dropoff, Instant.now());
    }

    public TransitionResult markPickedUp(Instant now) {

        Objects.requireNonNull(now, "now cant be null");

        if(this.status.equals(DeliveryStatus.PICKED_UP)) {
            return new TransitionResult.Idempotent();
        }
        else if(!this.status.equals(DeliveryStatus.ASSIGNED)) {
            return new TransitionResult.Stale("cannot mark picked up from" + this.status);
        }

        this.pickedUpAt = now;
        this.updatedAt = Instant.now();
        this.status = DeliveryStatus.PICKED_UP;
        return new TransitionResult.Applied();
    }

    public TransitionResult markDelivered(Instant now) {
        Objects.requireNonNull(now, "now cant be null");
        if(!this.status.equals(DeliveryStatus.PICKED_UP)){
            return new TransitionResult.Stale("cannot mark as delivered except status picked up");
        }
        this.status = DeliveryStatus.DELIVERED;
        this.updatedAt = now;
        this.deliveredAt = now;
        return new TransitionResult.Applied();
    }

    public TransitionResult cancel() {
        throw new UnsupportedOperationException("cancel is not implemented yet");
    }

    public Location getPickupLocation() {
        return new Location(pickupLat, pickupLon);
    }

    public Location getDropoffLocation() {
        return new Location(dropoffLat, dropoffLon);
    }
}
