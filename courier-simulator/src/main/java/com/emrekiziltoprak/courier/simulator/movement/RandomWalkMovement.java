package com.emrekiziltoprak.courier.simulator.movement;

import com.emrekiziltoprak.courier.simulator.model.CourierState;

import java.util.concurrent.ThreadLocalRandom;

public class RandomWalkMovement implements MovementStrategy {
    private static final double METERS_PER_DEGREE = 111_320.0;

    @Override
    public void move(CourierState state, long elapsedMs) {
        double seconds = elapsedMs / 1000.0;
        double newBearing = (state.bearing() + ThreadLocalRandom.current().nextDouble(-25, 25) + 360) % 360;
        double newSpeed = ThreadLocalRandom.current().nextDouble(3, 10);

        double meters = newSpeed * seconds;
        double radians = Math.toRadians(newBearing);

        double newLat = state.lat() + (meters * Math.cos(radians) / METERS_PER_DEGREE);
        double newLon = state.lon() + (meters * Math.sin(radians) / (METERS_PER_DEGREE * Math.cos(Math.toRadians(newLat))));

        state.updatePosition(newLat, newLon, newSpeed, newBearing);
    }
}
