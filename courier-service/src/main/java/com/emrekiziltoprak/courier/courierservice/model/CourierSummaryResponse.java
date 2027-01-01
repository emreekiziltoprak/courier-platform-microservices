package com.emrekiziltoprak.courier.courierservice.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record CourierSummaryResponse(
        Instant generatedAt,
        int live,
        int silent,
        List<AreaSummary> areas
) {
    public CourierSummaryResponse {
        Objects.requireNonNull(generatedAt, "generatedAt cant be null");
        Objects.requireNonNull(areas, "areas cant be null");
    }
}
