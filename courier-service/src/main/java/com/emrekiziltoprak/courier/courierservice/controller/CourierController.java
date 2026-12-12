package com.emrekiziltoprak.courier.courierservice.controller;

import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierResponse;
import com.emrekiziltoprak.courier.courierservice.service.CourierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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


}
