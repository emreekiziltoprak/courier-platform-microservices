package com.emrekiziltoprak.courier.simulator.model;

import java.util.concurrent.ThreadLocalRandom;

public class CourierState {
    private final String courierId;
    private double lat;
    private double lon;
    private double bearing;
    private double speed;

    public CourierState(String courierId, double startLat, double startLon) {
        this.courierId = courierId;
        this.lat = startLat + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        this.lon = startLon + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        this.bearing = ThreadLocalRandom.current().nextDouble(360);
    }

    public String courierId() { return courierId; }
    public double lat() { return lat; }
    public double lon() { return lon; }
    public double bearing() { return bearing; }
    public double speed() { return speed; }

    public void updatePosition(double lat, double lon, double speed, double bearing) {
        this.lat = lat;
        this.lon = lon;
        this.speed = speed;
        this.bearing = bearing;
    }

    public LocationPayload toPayload() {
        return new LocationPayload(lat, lon, speed, (int) bearing);
    }
}