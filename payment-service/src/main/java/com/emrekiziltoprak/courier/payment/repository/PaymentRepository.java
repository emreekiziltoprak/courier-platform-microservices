package com.emrekiziltoprak.courier.payment.repository;

import com.emrekiziltoprak.courier.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /** CancelPayment and CapturePayment only carry the orderId. */
    Optional<Payment> findByOrderId(UUID orderId);


}
