package com.emrekiziltoprak.courier.courierservice.model;

import java.util.List;
import java.util.Objects;

public sealed interface TransitionResult {
    record Applied() implements TransitionResult {}
    record Idempotent() implements TransitionResult {}
    record Stale(String reason) implements TransitionResult {
        public Stale {
            Objects.requireNonNull(reason, "reason cant be null");
        }
    }
    record Conflict(List<String> details) implements TransitionResult {
        public Conflict {
            details = List.copyOf(Objects.requireNonNull(details, "details cant be null"));
        }
    }
}
