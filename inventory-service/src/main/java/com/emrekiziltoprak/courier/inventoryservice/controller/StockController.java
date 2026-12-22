package com.emrekiziltoprak.courier.inventoryservice.controller;

import com.emrekiziltoprak.courier.inventoryservice.model.AddStockRequest;
import com.emrekiziltoprak.courier.inventoryservice.model.AddStockResponse;
import com.emrekiziltoprak.courier.inventoryservice.model.RestockRequest;
import com.emrekiziltoprak.courier.inventoryservice.model.StockResponse;
import com.emrekiziltoprak.courier.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    //todo add stock
    @PostMapping("/add")
    public AddStockResponse addStock(@Valid @RequestBody AddStockRequest request) {
        return inventoryService.addStock(request);
    }

    @GetMapping
    public ResponseEntity<Page<StockResponse>> getCouriers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
       return ResponseEntity.ok(inventoryService.getAllStocks(page, limit));
    }
}
