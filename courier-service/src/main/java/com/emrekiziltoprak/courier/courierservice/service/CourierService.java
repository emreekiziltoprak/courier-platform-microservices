    package com.emrekiziltoprak.courier.courierservice.service;

    import
            com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
    import com.emrekiziltoprak.courier.contract.event.CourierAssigned;
    import com.emrekiziltoprak.courier.contract.event.Delivered;
    import com.emrekiziltoprak.courier.contract.geo.Location;
    import com.emrekiziltoprak.courier.courierservice.exception.CourierAlreadyAssignedError;
    import com.emrekiziltoprak.courier.courierservice.exception.CourierConflictException;
    import com.emrekiziltoprak.courier.courierservice.exception.CourierNotFoundException;
    import com.emrekiziltoprak.courier.courierservice.exception.StaleCourierTransitionException;
    import com.emrekiziltoprak.courier.courierservice.mapper.CourierMapper;
    import com.emrekiziltoprak.courier.courierservice.model.*;
    import com.emrekiziltoprak.courier.courierservice.redis.CourierRedisState;
    import com.emrekiziltoprak.courier.courierservice.redis.CourierRedisStore;
    import com.emrekiziltoprak.courier.courierservice.repository.CourierRepository;
    import com.emrekiziltoprak.courier.domain.TransitionResult;
    import com.emrekiziltoprak.courier.outbox.OutboxWriter;
    import jakarta.transaction.Transactional;
    import lombok.RequiredArgsConstructor;
    import lombok.extern.slf4j.Slf4j;
    import org.springframework.data.domain.Page;
    import org.springframework.data.domain.PageRequest;
    import org.springframework.data.domain.Pageable;
    import org.springframework.stereotype.Service;

    import java.time.Instant;
    import java.util.List;
    import java.util.Objects;
    import java.util.Optional;
    import java.util.UUID;

    import static com.emrekiziltoprak.courier.contract.Topics.COURIER_EVENTS;
    @Slf4j
    @RequiredArgsConstructor
    @Service
    public class CourierService {

        private final OutboxWriter writer;
        private final CourierRepository repository;
        private final CourierMapper mapper;
        private final CourierRedisStore locationStore;
        @Transactional
        public void assign(AssignCourier command) {
            Instant now = Instant.now();
            Optional<Courier> courierControl = repository.findByOrderId(command.orderId());
            if(courierControl.isPresent()) {
                    throw new CourierAlreadyAssignedError("Courier"+ courierControl.get().getId()+"is already assigned");
            }
            else {
                Optional<Courier> courier = repository.findNextAvailable(CourierStatus.AVAILABLE, Courier.oldestFreshLocation(now));
                //TODO:: assign this courier to order in cmd
                if(courier.isPresent()){
                    courier.get().assignTo(command.orderId(), now);
                    writer.writeToDB("Courier",COURIER_EVENTS, new CourierAssigned(command.orderId(), courier.get().getId(), command.pickupLocation()));
                }
            }
        }

        @Transactional
        public void goOnline(UUID courierId, Location location) {
            Objects.requireNonNull(courierId, "courierId cant be null");
            Objects.requireNonNull(location, "location cant be null");
            Courier courier = repository.findById(courierId)
                    .orElseThrow(() -> new CourierNotFoundException(courierId));
            courier.goOnline(location);
        }

        public void updateLocation(UUID courierId, LocationUpdateRequest request) {
            Objects.requireNonNull(courierId, "courierId cant be null");
            Objects.requireNonNull(request, "request cant be null");
            Location location = new Location(request.latitude(), request.longitude());
            Courier courier = repository.findById(courierId)
                    .orElseThrow(() -> new CourierNotFoundException(courierId));
            locationStore.save(courierId, location.latitude(), location.longitude(),
                    courier.getStatus(), request.bearing(), request.speed(), Instant.now());
        }

        public AddCourierResponse addCourier(AddCourierRequest addCourierRequest) {
            Courier courier = mapper.toCourier(addCourierRequest);
            return mapper.toResponse(repository.save(courier));
        }

        public Page<CourierResponse> getCouriers(int page, int limit) {
            int pageIndex = Math.max(0, page - 1);
            Pageable pageable = PageRequest.of(pageIndex, limit);

            Page<Courier> courierPage = repository.findAll(pageable);
            return courierPage.map(mapper::toCourierResponse);
        }

        public List<NearbyCourier> findNearby(Location center, double radiusKm, int limit) {
            Objects.requireNonNull(center, "center cant be null");
            return locationStore.findNearbyAvailable(center, radiusKm, limit);
        }

        public CourierDetailResponse getCourier(UUID courierId) {
            Objects.requireNonNull(courierId, "courierId cant be null");
            Courier courier = repository.findById(courierId)
                    .orElseThrow(() -> new CourierNotFoundException(courierId));

            Optional<Instant> lastSeen = locationStore.findLastSeen(courierId);
            CourierRedisState live = lastSeen.isPresent() ? locationStore.getLocation(courierId) : null;
            Location location = live != null ? new Location(live.lat(), live.lon()) : courier.getLocation();

            return mapper.toDetailResponse(courier, location,
                    lastSeen.orElse(courier.getLocationUpdatedAt()), lastSeen.isPresent());
        }

        @Transactional
        public void releaseCourier(Delivered command) {
            Optional<Courier> courier = repository.findById(command.courierId());

            if(courier.isEmpty()) {
                throw new CourierNotFoundException(command.courierId());
            }
            else {
                TransitionResult result = courier.get().release(command.orderId());

                switch (result) {
                    case TransitionResult.Stale stale -> {
                        throw new StaleCourierTransitionException(stale.reason());
                    }
                    case TransitionResult.Idempotent idempotent -> {
                        log.debug("Courier {} is busy", courier);
                    }
                    case TransitionResult.Conflict conflict -> {
                        throw new CourierConflictException(conflict.details());
                    }
                    case TransitionResult.Applied applied -> {
                        return;
                    }
                }
            }

        }
    }
