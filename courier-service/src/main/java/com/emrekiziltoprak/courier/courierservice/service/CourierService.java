    package com.emrekiziltoprak.courier.courierservice.service;

    import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
    import com.emrekiziltoprak.courier.courierservice.exception.CourierAlreadyAssignedError;
    import com.emrekiziltoprak.courier.courierservice.mapper.CourierMapper;
    import com.emrekiziltoprak.courier.courierservice.model.*;
    import com.emrekiziltoprak.courier.courierservice.repository.CourierRepository;
    import jakarta.transaction.Transactional;
    import lombok.RequiredArgsConstructor;
    import org.springframework.data.domain.Page;
    import org.springframework.data.domain.PageRequest;
    import org.springframework.data.domain.Pageable;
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

        public Page<CourierResponse> getCouriers(int page, int limit) {
            int pageIndex = Math.max(0, page - 1);
            Pageable pageable = PageRequest.of(pageIndex, limit);

            Page<Courier> courierPage = repository.findAll(pageable);
            return courierPage.map(mapper::toCourierResponse);
        }
    }
