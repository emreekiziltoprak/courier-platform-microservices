package com.emrekiziltoprak.courier.simulator.movement;

import com.emrekiziltoprak.courier.simulator.model.CourierState;

public interface MovementStrategy {
    void move(CourierState state, long elapsedMs);
}
