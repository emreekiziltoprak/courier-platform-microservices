package com.emrekiziltoprak.courier.inventoryservice.controller;

import com.emrekiziltoprak.courier.inventoryservice.model.RestockRequest;
import com.emrekiziltoprak.courier.inventoryservice.model.StockResponse;
import com.emrekiziltoprak.courier.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/stocks")
@RequiredArgsConstructor
public class StockController {

    private final InventoryService inventoryService;

    @PostMapping("/{productId}/restock")
    public StockResponse restock(@PathVariable UUID productId, @Valid @RequestBody RestockRequest request) {
        return inventoryService.restock(productId, request.quantity());
    }
}
