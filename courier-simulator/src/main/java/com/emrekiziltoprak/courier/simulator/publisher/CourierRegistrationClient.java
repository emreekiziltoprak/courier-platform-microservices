// publisher/CourierRegistrationClient.java
package com.emrekiziltoprak.courier.simulator.publisher;

import com.emrekiziltoprak.courier.simulator.model.CourierState;
import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public class CourierRegistrationClient {
    private static final Pattern COURIER_ID = Pattern.compile("\"courierId\"\\s*:\\s*\"([^\"]+)\"");

    private final HttpClient http;
    private final String baseApiUrl;
    private final Duration requestTimeout;


    /**
     * Registers a new courier and sets its initial location and online status.
     *
     * @param number the number used to generate the courier's surname
     * @param startLat the courier's starting latitude
     * @param startLon the courier's starting longitude
     * @return the courier state containing its ID and initial location
     * @throws Exception if an API request fails or returns an invalid response
     */
    public CourierState registerAndGoOnline(int number, double startLat, double startLon) throws Exception {
        //create random courier information
        String registerJson = """
                {"courierName":"Sim","courierSurname":"Kurye %d","phoneNumber":"+9055%08d","vehicleType":"MOTORCYCLE"}
                """.formatted(number, ThreadLocalRandom.current().nextInt(100_000_000));

        HttpResponse<String> created = post(baseApiUrl, registerJson);

        Matcher id = COURIER_ID.matcher(created.body());

        if (created.statusCode() != 201 || !id.find()) {
            throw new IllegalStateException("Register failed: HTTP " + created.statusCode() + " " + created.body());
        }

        CourierState state = new CourierState(id.group(1), startLat, startLon);
        String onlineJson = String.format(Locale.ROOT, "{\"latitude\":%.6f,\"longitude\":%.6f}", state.lat(), state.lon());

        HttpResponse<String> online = post(baseApiUrl + "/" + state.courierId() + "/online", onlineJson);
        if (online.statusCode() != 204) {
            throw new IllegalStateException("Go online failed: HTTP " + online.statusCode() + " " + online.body());
        }
        return state;
    }

    private HttpResponse<String> post(String url, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(requestTimeout)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}