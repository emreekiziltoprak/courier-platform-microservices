package com.emrekiziltoprak.courier.orderservice.repository;

import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @Query("select o.id from Order o where o.status = :status and o.courierDeadline < :now")
    List<UUID> findIdsWithExpiredCourierDeadline(@Param("status") OrderStatus status,
                                                 @Param("now") Instant now);
}
