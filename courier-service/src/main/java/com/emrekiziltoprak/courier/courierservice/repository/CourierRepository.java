package com.emrekiziltoprak.courier.courierservice.repository;

import com.emrekiziltoprak.courier.courierservice.model.Courier;
import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;

import java.util.Optional;
import java.util.UUID;

public interface CourierRepository extends JpaRepository<Courier, UUID> {
    //pessimistic write for race conditions FOR UPDATE SKIP LOCK
    //find available courier
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("""
            SELECT c FROM Courier c
             WHERE c.id = :courierId AND c.status = :status
            """)
    Optional<Courier> findRelatedCourier(UUID courierId, CourierStatus status);

    //find related courier with orderId to determine if courier is assigned for duplicate command
    Optional<Courier> findByOrderId(UUID orderId);
}
