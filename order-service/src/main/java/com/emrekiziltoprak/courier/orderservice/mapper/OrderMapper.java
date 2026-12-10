package com.emrekiziltoprak.courier.orderservice.mapper;

import com.emrekiziltoprak.courier.contract.inventory.StockItem;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.model.CreateOrderRequest;
import com.emrekiziltoprak.courier.orderservice.model.OrderResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "orderId", source = "id")
    OrderResponse toResponse(Order order);

    List<OrderItem> toOrderItem(List<CreateOrderRequest.Item> items);

    List<StockItem> toStockItems(List<OrderItem> items);

}
