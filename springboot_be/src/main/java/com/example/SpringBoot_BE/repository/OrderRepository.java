package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Order;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends MongoRepository<Order, ObjectId> {
    Optional<Order> findByOrderCode(String orderCode);

    boolean existsByOrderCode(String orderCode);

    Page<Order> findByUserIdOrderByCreatedAtDesc(ObjectId userId, Pageable pageable);

    Optional<Order> findByOrderCodeAndUserId(String orderCode, ObjectId userId);

    List<Order> findAllByStatusAndPaymentMethodAndCreatedAtBefore(String status, String paymentMethod, LocalDateTime createdAt);

    List<Order> findByStatusAndDeliveredAtBefore(String status, LocalDateTime cutoff);

    Optional<Order> findTopByCheckoutSessionIdAndStatusAndPaymentMethodAndCreatedAtAfter(
            String checkoutSessionId,
            String status,
            String paymentMethod,
            LocalDateTime createdAt
    );
}
