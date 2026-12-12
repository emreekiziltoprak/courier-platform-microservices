package com.emrekiziltoprak.courier.courierservice.controller;

import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierResponse;
import com.emrekiziltoprak.courier.courierservice.model.CourierResponse;
import com.emrekiziltoprak.courier.courierservice.service.CourierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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


}
