package com.emrekiziltoprak.courier.inventoryservice.repository;

import com.emrekiziltoprak.courier.inventoryservice.entity.ReservationStatus;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservationId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.UUID;

public interface StockReservationRepository extends JpaRepository<StockReservation, StockReservationId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<StockReservation> findByIdOrderIdAndStatusOrderByIdProductId(UUID orderId, ReservationStatus status);

}
