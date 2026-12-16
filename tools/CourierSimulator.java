import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plays the role of courier phones: registers a few couriers, brings them online
 * and keeps posting moving GPS positions until stopped with Ctrl+C.
 *
 * <p>Run: {@code java tools/CourierSimulator.java [couriers] [intervalSeconds] [baseUrl]}
 */
public class CourierSimulator {

    private static final Pattern COURIER_ID = Pattern.compile("\"courierId\"\\s*:\\s*\"([^\"]+)\"");
    private static final double START_LAT = 41.0082;
    private static final double START_LON = 28.9784;
    private static final double METERS_PER_DEGREE = 111_320;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int interval = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        String api = (args.length > 2 ? args[2] : "http://localhost:8083") + "/api/v1/courier";

        List<Phone> phones = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            phones.add(register(api, i));
        }

        while (true) {
            for (Phone phone : phones) {
                phone.move(interval);
                int status = post(api + "/" + phone.courierId + "/location", phone.locationJson()).statusCode();
                System.out.printf(Locale.ROOT, "%s  %.5f, %.5f  HTTP %d%n",
                        phone.courierId, phone.lat, phone.lon, status);
            }
            Thread.sleep(interval * 1000L);
        }
    }

    private static Phone register(String api, int number) throws Exception {
        String courier = """
                {"courierName":"Sim","courierSurname":"Kurye %d","phoneNumber":"+9055%08d","vehicleType":"MOTORCYCLE"}
                """.formatted(number, ThreadLocalRandom.current().nextInt(100_000_000));

        HttpResponse<String> created = post(api, courier);
        Matcher id = COURIER_ID.matcher(created.body());
        if (created.statusCode() != 201 || !id.find()) {
            throw new IllegalStateException("register failed: HTTP " + created.statusCode() + " " + created.body());
        }

        Phone phone = new Phone(id.group(1));
        HttpResponse<String> online = post(api + "/" + phone.courierId + "/online",
                String.format(Locale.ROOT, "{\"latitude\":%.6f,\"longitude\":%.6f}", phone.lat, phone.lon));
        if (online.statusCode() != 204) {
            throw new IllegalStateException("go online failed: HTTP " + online.statusCode() + " " + online.body());
        }
        return phone;
    }

    private static HttpResponse<String> post(String url, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static final class Phone {
        private final String courierId;
        private double lat = START_LAT + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        private double lon = START_LON + ThreadLocalRandom.current().nextDouble(-0.01, 0.01);
        private double bearing = ThreadLocalRandom.current().nextDouble(360);
        private double speed;

        private Phone(String courierId) {
            this.courierId = courierId;
        }

        private void move(int seconds) {
            bearing = (bearing + ThreadLocalRandom.current().nextDouble(-25, 25) + 360) % 360;
            speed = ThreadLocalRandom.current().nextDouble(3, 10);
            double meters = speed * seconds;
            double radians = Math.toRadians(bearing);
            lat += meters * Math.cos(radians) / METERS_PER_DEGREE;
            lon += meters * Math.sin(radians) / (METERS_PER_DEGREE * Math.cos(Math.toRadians(lat)));
        }

        private String locationJson() {
            return String.format(Locale.ROOT, "{\"latitude\":%.6f,\"longitude\":%.6f,\"speed\":%.1f,\"bearing\":%d}",
                    lat, lon, speed, (int) bearing);
        }
    }
}
