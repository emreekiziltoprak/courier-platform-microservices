package com.emrekiziltoprak.courier.courierservice.model;

import java.util.Objects;

public record AreaSummary(
        String area,
        Integer available,
        Integer busy,
        Double averageSpeed
) {
    public AreaSummary {
        Objects.requireNonNull(area, "area cant be null");
        if (available == null) {
            available = 0;
        }
        if (busy == null) {
            busy = 0;
        }
        if (averageSpeed == null) {
            averageSpeed = (double) 0;
        }
    }
}
