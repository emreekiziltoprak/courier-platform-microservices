package com.emrekiziltoprak.courier.orderservice.repository;

import com.emrekiziltoprak.courier.orderservice.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
}
