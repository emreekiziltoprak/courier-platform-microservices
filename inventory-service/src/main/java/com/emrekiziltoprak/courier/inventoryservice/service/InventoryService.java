package com.emrekiziltoprak.courier.inventoryservice.service;

import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.event.stock.OutOfStock;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import com.emrekiziltoprak.courier.contract.inventory.StockItem;
import com.emrekiziltoprak.courier.inventoryservice.entity.Stock;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.mapper.InventoryMapper;
import com.emrekiziltoprak.courier.inventoryservice.model.AddStockRequest;
import com.emrekiziltoprak.courier.inventoryservice.model.AddStockResponse;
import com.emrekiziltoprak.courier.inventoryservice.model.StockResponse;
import com.emrekiziltoprak.courier.inventoryservice.repository.InventoryRepository;
import com.emrekiziltoprak.courier.inventoryservice.repository.StockReservationRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository repository;
    private final InventoryMapper inventoryMapper;
    private final StockReservationRepository stockReservationRepository;
    private final OutboxWriter outboxWriter;


    @Transactional
    public StockResponse restock(UUID productId, int quantity) {
        Objects.requireNonNull(productId, "productId cant be null");
        Stock stock = repository.findForUpdateByProductId(productId)
                .orElseGet(() -> Stock.of(productId, 0, ""));
        stock.restock(quantity);
        return inventoryMapper.toStockResponse(repository.save(stock));
    }

    // Works for each item with different product IDs
    @Transactional
    public void reserveStock(ReserveStock cmd) {
        // TODO: Implement stock reservation
        UUID orderId = cmd.orderId();
        StockReservation stockReservation = null;
        // Different items with different product IDs
        List<StockItem> items = cmd.items();

        //stock empty control at first
        for (StockItem item : items) {
            Optional<Stock> stock = repository.findByProductIdAndAvailableGreaterThanEqual(item.productId(), item.quantity());
            if (stock.isEmpty()) {
                outboxWriter.writeToDB("StockReservation", Topics.INVENTORY_EVENTS, new OutOfStock(orderId));
                return;
            }
        }

        for (StockItem item : items) {
            Optional<Stock> stock = repository.findByProductIdAndAvailableGreaterThanEqual(item.productId(), item.quantity());

            stockReservation = StockReservation.of(orderId, item.productId(), item.quantity());

            stock.get().reserve(item.quantity());

            stockReservationRepository.save(stockReservation);

        }
        outboxWriter.writeToDB("StockReservation", Topics.INVENTORY_EVENTS, new StockReserved(orderId));
    }

    public AddStockResponse addStock(AddStockRequest request) {
        Stock stock = Stock.of(request.productId(), request.quantity(), request.stockName());
        return inventoryMapper.toAddStockResponse(repository.save(stock));
    }

    public Page<StockResponse> getAllStocks(int page, int limit) {
        int pageIndex = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(pageIndex, limit);
        Page<Stock> stockPage = repository.findAll(pageable);
        return stockPage.map(inventoryMapper::toStockResponse);
    }
}
