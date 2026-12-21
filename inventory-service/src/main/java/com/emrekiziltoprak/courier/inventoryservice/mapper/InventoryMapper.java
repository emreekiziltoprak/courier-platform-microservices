package com.emrekiziltoprak.courier.inventoryservice.mapper;

import com.emrekiziltoprak.courier.contract.inventory.StockItem;
import com.emrekiziltoprak.courier.inventoryservice.entity.ReservationStatus;
import com.emrekiziltoprak.courier.inventoryservice.entity.Stock;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.model.StockReservationResponseDTO;
import com.emrekiziltoprak.courier.inventoryservice.model.StockResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InventoryMapper {
    StockReservationResponseDTO toResponse(StockReservation stockReservation);
    StockItem toStockItem(Stock stock);
    StockResponse toStockResponse(Stock stock);
}