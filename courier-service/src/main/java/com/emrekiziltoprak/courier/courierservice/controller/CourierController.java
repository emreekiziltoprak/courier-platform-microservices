package com.emrekiziltoprak.courier.courierservice.controller;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierResponse;
import com.emrekiziltoprak.courier.courierservice.model.CourierDetailResponse;
import com.emrekiziltoprak.courier.courierservice.model.CourierResponse;
import com.emrekiziltoprak.courier.courierservice.model.GoOnlineRequest;
import com.emrekiziltoprak.courier.courierservice.model.LocationUpdateRequest;
import com.emrekiziltoprak.courier.courierservice.model.NearbyCourier;
import com.emrekiziltoprak.courier.courierservice.service.CourierService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courier")
@RequiredArgsConstructor
public class CourierController {
    private final CourierService courierService;

    @PostMapping
    public ResponseEntity<AddCourierResponse> createCourier(@Valid @RequestBody AddCourierRequest request) {
        AddCourierResponse response = courierService.addCourier(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<CourierResponse>> getCouriers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(courierService.getCouriers(page, limit));
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<NearbyCourier>> findNearby(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "3") @Positive @DecimalMax("50") double radiusKm,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit
    ) {
        return ResponseEntity.ok(courierService.findNearby(new Location(lat, lon), radiusKm, limit));
    }

    @GetMapping("/{courierId}")
    public ResponseEntity<CourierDetailResponse> getCourier(@PathVariable UUID courierId) {
        return ResponseEntity.ok(courierService.getCourier(courierId));
    }

    @PostMapping("/{courierId}/online")
    public ResponseEntity<Void> goOnline(
            @PathVariable UUID courierId,
            @Valid @RequestBody GoOnlineRequest request
    ) {
        courierService.goOnline(courierId, new Location(request.latitude(), request.longitude()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{courierId}/location")
    public ResponseEntity<Void> updateLocation(
            @PathVariable UUID courierId,
            @Valid @RequestBody LocationUpdateRequest request
    ) {
        courierService.updateLocation(courierId, request);
        return ResponseEntity.noContent().build();
    }

}
