package com.emrekiziltoprak.courier.inventoryservice.repository;

import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservationId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockReservationRepository extends JpaRepository<StockReservation, StockReservationId> {

}
