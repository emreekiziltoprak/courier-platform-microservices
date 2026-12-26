// model/LocationPayload.java
package com.emrekiziltoprak.courier.simulator.model;

import java.util.Locale;

public record LocationPayload(double latitude, double longitude, double speed, int bearing) {
    public String toJson() {
        return String.format(Locale.ROOT,
                "{\"latitude\":%.6f,\"longitude\":%.6f,\"speed\":%.1f,\"bearing\":%d}",
                latitude, longitude, speed, bearing);
    }
}