package com.emrekiziltoprak.courier.deliveryservice.mapper;

import com.emrekiziltoprak.courier.deliveryservice.model.Delivery;
import com.emrekiziltoprak.courier.deliveryservice.model.DeliveryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryMapper {

    @Mapping(source = "id", target = "deliveryId")
    DeliveryResponse toResponse(Delivery delivery);
}
