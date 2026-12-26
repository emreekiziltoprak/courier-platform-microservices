// publisher/HttpLocationPublisher.java
package com.emrekiziltoprak.courier.simulator.publisher;

import com.emrekiziltoprak.courier.simulator.model.CourierState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@RequiredArgsConstructor
public class HttpLocationPublisher implements LocationPublisher {

    private final HttpClient http;
    private final String baseApiUrl;
    private final Duration requestTimeout;

    /**
     * sends current courier location information
     * @param state the couriers current state
     * @throws Exception if the request fails
     */
    @Override
    public void publish(CourierState state) throws Exception {

        // Çok sık çalışacağı için DEBUG seviyesinde tutmak konsolu boğmaz
        log.info("Konum gönderiliyor -> courierId={}, lat={}, lon={}",
                state.courierId(), state.lat(), state.lon());


        HttpRequest request = HttpRequest.newBuilder(URI.create(baseApiUrl + "/" + state.courierId() + "/location"))
                .header("Content-Type", "application/json")
                .timeout(requestTimeout)
                .POST(HttpRequest.BodyPublishers.ofString(state.toPayload().toJson()))
                .build();

        HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Location HTTP " + response.statusCode());
        }
    }
}