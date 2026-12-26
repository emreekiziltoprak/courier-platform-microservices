package com.emrekiziltoprak.courier.simulator.engine;

import com.emrekiziltoprak.courier.courierservice.model.Courier;
import com.emrekiziltoprak.courier.simulator.model.CourierState;
import com.emrekiziltoprak.courier.simulator.movement.MovementStrategy;
import com.emrekiziltoprak.courier.simulator.movement.RandomWalkMovement;
import com.emrekiziltoprak.courier.simulator.publisher.CourierRegistrationClient;
import com.emrekiziltoprak.courier.simulator.publisher.HttpLocationPublisher;
import com.emrekiziltoprak.courier.simulator.publisher.LocationPublisher;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.hibernate.internal.util.collections.ArrayHelper.forEach;

public class CourierSimulationService {
    private static final String DEFAULT_BASE_API_URL =
            "http://localhost:8083/api/v1/courier";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(1);
    private final CountDownLatch stopLatch;
    private final CourierRegistrationClient client;
    private final MovementStrategy movementStrategy;
    private final LocationPublisher locationPublisher;
    private final SimulationMetrics metrics;
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public CourierSimulationService(HttpClient http, Duration requestTimeout, SimulationMetrics metrics, CountDownLatch stopLatch) {
        this.stopLatch = stopLatch;
        this.metrics = new SimulationMetrics();
        this.client = new CourierRegistrationClient(http, DEFAULT_BASE_API_URL, DEFAULT_TIMEOUT);
        this.movementStrategy = new RandomWalkMovement();
        this.locationPublisher = new HttpLocationPublisher(http, DEFAULT_BASE_API_URL, DEFAULT_TIMEOUT);
    }

    public static void main(String[] args) throws IOException {
        CourierSimulationService service = new CourierSimulationService(
                HttpClient.newHttpClient(),
                DEFAULT_TIMEOUT,
                new SimulationMetrics(),
                new CountDownLatch(Integer.parseInt(args[0]))
        );
        service.start(args);
    }


    public void start(String[] args) throws IOException {
        int courierNumber = Integer.parseInt(args[0]);
        int delay = Integer.parseInt(args[1]);
        List<CourierState> couriersList = new ArrayList<>(courierNumber);

        try {

            //generate couriers
            for (int i = 0; i < courierNumber; i++) {
                double latitude = ThreadLocalRandom.current()
                        .nextDouble(36.0, 42.0);
                double longitude = ThreadLocalRandom.current()
                        .nextDouble(26.0, 45.0);
                CourierState courierState = client.registerAndGoOnline(i, latitude, longitude);
                couriersList.add(courierState);
            }

            Semaphore inFlightLimit = new Semaphore(10);

            //
            for (CourierState courier : couriersList) {
                Runnable onFinish = () -> {
                    stopLatch.countDown();
                    System.out.println("Courier finished!");
                };
                //define task to be executed
                CourierWorker courierWorker = new CourierWorker(courier, delay,
                        movementStrategy,locationPublisher, inFlightLimit, metrics, onFinish );
                executor.execute(courierWorker);

            }
            stopLatch.await();

        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void closeService() {
        executor.shutdownNow();
    }
}