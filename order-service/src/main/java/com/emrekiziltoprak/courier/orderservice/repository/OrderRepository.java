package com.emrekiziltoprak.courier.orderservice.repository;

import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Query("select o.id from Order o")
    Page<UUID> findOrderIds(Pageable pageable);

    @Query("select o from Order o left join fetch o.items where o.id in :orderIds order by " +
            "o.createdAt desc")
    List<Order> findOrderAll(List<UUID> orderIds);
}


//todo:: OrderItem with in
//todo:: Order ids take
