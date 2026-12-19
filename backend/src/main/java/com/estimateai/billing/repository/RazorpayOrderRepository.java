package com.estimateai.billing.repository;

import com.estimateai.billing.domain.RazorpayOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RazorpayOrderRepository extends JpaRepository<RazorpayOrder, UUID> {
    Optional<RazorpayOrder> findByRazorpayOrderId(String razorpayOrderId);
}
