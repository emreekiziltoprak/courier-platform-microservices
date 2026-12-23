package com.emrekiziltoprak.courier.deliveryservice.controller;

import com.emrekiziltoprak.courier.deliveryservice.model.DeliveryResponse;
import com.emrekiziltoprak.courier.deliveryservice.service.DeliveryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class DeliveryController {
    private final DeliveryService deliveryService;

    @GetMapping
    public ResponseEntity<Page<DeliveryResponse>> getDeliveries(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit
    ) {
        return ResponseEntity.ok(deliveryService.getDeliveries(page, limit));
    }

    @GetMapping("/{deliveryId}")
    public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable UUID deliveryId) {
        return ResponseEntity.ok(deliveryService.getDelivery(deliveryId));
    }

    @PostMapping("/{deliveryId}/pickup")
    public ResponseEntity<Void> pickUp(@PathVariable UUID deliveryId) {
        deliveryService.pickUp(deliveryId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{deliveryId}/deliver")
    public ResponseEntity<Void> deliver(@PathVariable UUID deliveryId) {
        deliveryService.deliver(deliveryId);
        return ResponseEntity.ok().build();
    }
}
