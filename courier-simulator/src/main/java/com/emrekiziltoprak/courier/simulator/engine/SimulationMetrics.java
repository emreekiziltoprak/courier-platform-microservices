// engine/SimulationMetrics.java
package com.emrekiziltoprak.courier.simulator.engine;

import java.util.concurrent.atomic.AtomicLong;

public class SimulationMetrics {
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();

    public void recordSuccess() { sent.incrementAndGet(); }
    public void recordFailure() { failed.incrementAndGet(); }

    public long totalSent() { return sent.get(); }
    public long totalFailed() { return failed.get(); }
}