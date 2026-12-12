    package com.emrekiziltoprak.courier.courierservice.service;

    import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
    import com.emrekiziltoprak.courier.courierservice.exception.CourierAlreadyAssignedError;
    import com.emrekiziltoprak.courier.courierservice.mapper.CourierMapper;
    import com.emrekiziltoprak.courier.courierservice.model.AddCourierRequest;
    import com.emrekiziltoprak.courier.courierservice.model.AddCourierResponse;
    import com.emrekiziltoprak.courier.courierservice.model.Courier;
    import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;
    import com.emrekiziltoprak.courier.courierservice.repository.CourierRepository;
    import jakarta.transaction.Transactional;
    import lombok.RequiredArgsConstructor;
    import org.springframework.stereotype.Service;

    import java.time.Instant;
    import java.util.Optional;

    @RequiredArgsConstructor
    @Service
    public class CourierService {

        private final CourierRepository repository;
        private final CourierMapper mapper;
        @Transactional
        public void assign(AssignCourier command) {
            Instant now = Instant.now();
            Optional<Courier> courierControl = repository.findByOrderId(command.orderId());
            if(courierControl.isPresent()) {
                    throw new CourierAlreadyAssignedError("Courier"+ courierControl.get().getId()+"is already assigned");
            }
            else {
                Optional<Courier> courier = repository.findNextAvailable(CourierStatus.AVAILABLE, now);
                //TODO:: assign this courier to order in cmd
                if(courier.isPresent()){
                    courier.get().assignTo(command.orderId(), now);
                }
            }
        }

        public AddCourierResponse addCourier(AddCourierRequest addCourierRequest) {
            Courier courier = mapper.toCourier(addCourierRequest);
            return mapper.toResponse(repository.save(courier));
        }
    }
