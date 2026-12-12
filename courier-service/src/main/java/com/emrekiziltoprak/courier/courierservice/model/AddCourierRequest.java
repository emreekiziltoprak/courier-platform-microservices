package com.emrekiziltoprak.courier.courierservice.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;


public record AddCourierRequest(
        @NotBlank(message = "Name is compulsory")
        @Size(max = 100)
        String courierName,

        @NotBlank(message = "Surname is compulsory")
        @Size(max = 100)
        String courierSurname,

        @NotBlank(message = "number is compulsory")
        @Size(max = 20)
        String phoneNumber,

        @NotNull(message = "Vehicle is compulsory")
        VehicleType vehicleType,

        UUID orderId,

        Double currentLongitude,
        Double currentLatitude


){}
