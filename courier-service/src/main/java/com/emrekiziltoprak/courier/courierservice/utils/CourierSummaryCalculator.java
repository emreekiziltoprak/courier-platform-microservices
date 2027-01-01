package com.emrekiziltoprak.courier.courierservice.utils;

import com.emrekiziltoprak.courier.courierservice.model.AreaSummary;
import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;
import com.emrekiziltoprak.courier.courierservice.model.CourierSummaryResponse;
import com.emrekiziltoprak.courier.courierservice.redis.CourierRedisState;
import com.emrekiziltoprak.courier.courierservice.service.H3Conf;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


//todo:: 2min+ == courier timeout
//geo_available dan --> aktif kuryeleri çek
//geo_state den --> hem aktif hem pasif kuryeleri çek
@Component
public class CourierSummaryCalculator {

    private final H3Conf h3;

    public CourierSummaryCalculator(H3Conf h3) {
        this.h3 = h3;
    }

    public CourierSummaryResponse calculateCourierSummary(List<CourierRedisState> courierState, int limit) throws IOException {

        AtomicInteger liveCouriers = new AtomicInteger(0);
        AtomicInteger downCouriers = new AtomicInteger(0);

        Instant generatedAt = Instant.now();
        //id + value
        HashMap<String, AreaSummary> areaInfo = new HashMap<>();
        //todo:: calculate h3 based fields according to courierState
        for (CourierRedisState courierRedisState : courierState) {
            try {

                //can be stale information!
                boolean isOnline = courierRedisState.status() != CourierStatus.OFFLINE;
                boolean isBusy = courierRedisState.status() == CourierStatus.BUSY;

                String courierAreaId = String.valueOf(h3.h3Core().latLngToCell(courierRedisState.lat(), courierRedisState.lon(), 9));
                AreaSummary summary = areaInfo.get(courierAreaId);

                Duration staleInfo = Duration.between(courierRedisState.updatedAt(), Instant.now());

                if (staleInfo.toMinutes() > 2) {
                    isOnline = false;
                    isBusy = false;
                    downCouriers.incrementAndGet();
                    continue;
                    //dont open area for down couriers
                }

                if (isOnline) {
                    liveCouriers.incrementAndGet();
                } else {
                    downCouriers.incrementAndGet();
                }

                boolean finalisonline = isOnline;
                boolean finalisbusy = isBusy;
                if (summary == null && courierRedisState.status() != CourierStatus.OFFLINE) {
                    //add area information with new courier
                    areaInfo.put(courierAreaId, new AreaSummary(courierAreaId, finalisonline && !finalisbusy ? 1 : 0, finalisbusy ? 1 : 0, finalisbusy ? courierRedisState.speed() : 0));
                } else if(courierRedisState.status() != CourierStatus.OFFLINE) {
                    //refresh area information with current courier
                    areaInfo.computeIfPresent(courierAreaId, (key, oldAreaInfo) ->
                            new AreaSummary(
                                    oldAreaInfo.area(),
                                    oldAreaInfo.available() + ((finalisonline && !finalisbusy) ? 1 : 0),
                                    oldAreaInfo.busy() + (finalisbusy ? 1 : 0),
                                    !finalisbusy ? oldAreaInfo.averageSpeed() : ((oldAreaInfo.averageSpeed() * oldAreaInfo.busy() + courierRedisState.speed()) / (oldAreaInfo.busy() + 1))
                            )
                    );
                }

            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        List<AreaSummary> areaSummaryList = areaInfo.values().stream()
                .sorted(Comparator.comparingInt(AreaSummary::available))
                .limit(limit)
                .toList();

        return new CourierSummaryResponse(generatedAt, liveCouriers.get(), downCouriers.get(), areaSummaryList);
    }

}
