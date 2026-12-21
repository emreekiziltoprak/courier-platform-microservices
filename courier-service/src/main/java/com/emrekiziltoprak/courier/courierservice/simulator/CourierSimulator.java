package com.emrekiziltoprak.courier.courierservice.simulator;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
import com.emrekiziltoprak.courier.courierservice.model.LocationUpdateRequest;
import com.emrekiziltoprak.courier.courierservice.model.VehicleType;
import com.emrekiziltoprak.courier.courierservice.service.CourierService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Component
@Profile("simulator")
public class CourierSimulator {

    private static final double START_LAT = 41.0082;
    private static final double START_LON = 28.9784;
    private static final double METERS_PER_DEGREE = 111_320;

    private final CourierService courierService;
    private final int count;
    private final double intervalSeconds;
    private final List<SimulatedCourier> couriers = new CopyOnWriteArrayList<>();

    public CourierSimulator(CourierService courierService,
                            @Value("${courier.simulator.count}") int count,
                            @Value("${courier.simulator.interval-ms}") long intervalMs) {
        this.courierService = Objects.requireNonNull(courierService, "courierService cant be null");
        this.count = count;
        this.intervalSeconds = intervalMs / 1000.0;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerCouriers() {
        for (int i = 1; i <= count; i++) {
            AddCourierRequest request = new AddCourierRequest(
                    "Sim",
                    "Kurye " + i,
                    "+9055%08d".formatted(ThreadLocalRandom.current().nextInt(100_000_000)),
                    VehicleType.MOTORCYCLE,
                    null, null, null);
            UUID courierId = courierService.addCourier(request).courierId();

            SimulatedCourier courier = new SimulatedCourier(courierId);
            courierService.goOnline(courierId, courier.location());
            couriers.add(courier);
        }
        log.info("Simulator registered {} couriers and brought them online", count);
    }

    @Scheduled(fixedDelayString = "${courier.simulator.interval-ms}")
    public void sendLocations() {
        for (SimulatedCourier courier : couriers) {
            courier.move(intervalSeconds);
            courierService.updateLocation(courier.id, courier.locationUpdate());
        }
    }

    private static final class SimulatedCourier {
        private final UUID id;
        private double lat = START_LAT + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        private double lon = START_LON + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        private double bearing = ThreadLocalRandom.current().nextDouble(360);
        private double speed;

        private SimulatedCourier(UUID id) {
            this.id = Objects.requireNonNull(id, "id cant be null");
        }

        private void move(double seconds) {
            bearing = (bearing + ThreadLocalRandom.current().nextDouble(-25, 25) + 360) % 360;
            speed = ThreadLocalRandom.current().nextDouble(3, 10);
            double meters = speed * seconds;
            double radians = Math.toRadians(bearing);
            lat += meters * Math.cos(radians) / METERS_PER_DEGREE;
            lon += meters * Math.sin(radians) / (METERS_PER_DEGREE * Math.cos(Math.toRadians(lat)));
        }

        private Location location() {
            return new Location(lat, lon);
        }

        private LocationUpdateRequest locationUpdate() {
            return new LocationUpdateRequest(lat, lon, speed, bearing);
        }
    }
}
