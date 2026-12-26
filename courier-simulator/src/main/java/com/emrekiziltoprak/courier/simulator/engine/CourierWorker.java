// engine/CourierWorker.java
package com.emrekiziltoprak.courier.simulator.engine;


import com.emrekiziltoprak.courier.simulator.model.CourierState;
import com.emrekiziltoprak.courier.simulator.movement.MovementStrategy;
import com.emrekiziltoprak.courier.simulator.publisher.LocationPublisher;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

/**
 * define thread run: simulates courier movement and periodically updates locations
 */
@RequiredArgsConstructor
public class CourierWorker implements Runnable {

    private final CourierState state;
    private final long intervalMs;
    private final MovementStrategy movement;
    private final LocationPublisher publisher;
    private final Semaphore inFlightLimit;
    private final SimulationMetrics metrics;
    private final Runnable onFinish;

    @Override
    public void run() {
        try {

            Thread.sleep(ThreadLocalRandom.current().nextLong(intervalMs));

            while (!Thread.currentThread().isInterrupted()) {
                long startNanos = System.nanoTime();

                movement.move(state, intervalMs);

                inFlightLimit.acquire();
                try {
                    publisher.publish(state);
                    metrics.recordSuccess();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    metrics.recordFailure();
                } finally {
                    inFlightLimit.release();
                }

                long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
                long sleepMs = intervalMs - elapsedMs;
                if (sleepMs > 0) {
                    Thread.sleep(sleepMs);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            onFinish.run();
        }
    }
}