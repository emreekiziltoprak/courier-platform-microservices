package com.emrekiziltoprak.courier.inventoryservice.repository;

import com.emrekiziltoprak.courier.inventoryservice.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Stock, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findByProductIdAndAvailableGreaterThanEqual(UUID productId, int quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findForUpdateByProductId(UUID productId);

}
