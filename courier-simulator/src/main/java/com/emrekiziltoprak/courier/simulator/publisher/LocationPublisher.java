package com.emrekiziltoprak.courier.simulator.publisher;

import com.emrekiziltoprak.courier.simulator.model.CourierState;

public interface LocationPublisher {
    void publish(CourierState state) throws Exception;
}