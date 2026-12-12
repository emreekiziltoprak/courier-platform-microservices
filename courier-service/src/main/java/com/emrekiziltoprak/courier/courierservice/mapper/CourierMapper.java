package com.emrekiziltoprak.courier.courierservice.mapper;

import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
import com.emrekiziltoprak.courier.courierservice.model.AddCourierResponse;
import com.emrekiziltoprak.courier.courierservice.model.Courier;
import com.emrekiziltoprak.courier.courierservice.model.CourierResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CourierMapper {

    default Courier toCourier(AddCourierRequest request) {
        return Courier.register(
                request.courierName(),
                request.courierSurname(),
                request.vehicleType(),
                request.phoneNumber());
    }

    @Mapping(source = "id", target = "courierId")
    AddCourierResponse toResponse(Courier courier);

    CourierResponse toCourierResponse(Courier courier);


}
