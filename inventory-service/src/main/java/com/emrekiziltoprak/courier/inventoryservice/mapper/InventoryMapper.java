package com.emrekiziltoprak.courier.inventoryservice.mapper;

import com.emrekiziltoprak.courier.contract.inventory.StockItem;
import com.emrekiziltoprak.courier.inventoryservice.entity.Stock;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.model.AddStockResponse;
import com.emrekiziltoprak.courier.inventoryservice.model.StockReservationResponseDTO;
import com.emrekiziltoprak.courier.inventoryservice.model.StockResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface InventoryMapper {
    StockReservationResponseDTO toResponse(StockReservation stockReservation);
    StockItem toStockItem(Stock stock);
    StockResponse toStockResponse(Stock stock);
    AddStockResponse toAddStockResponse(Stock stock);
}