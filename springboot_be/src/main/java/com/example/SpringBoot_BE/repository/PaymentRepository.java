package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Payment;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends MongoRepository<Payment, ObjectId> {
    Optional<Payment> findByPaymentOrderCode(Long paymentOrderCode);

    Optional<Payment> findByOrderId(ObjectId orderId);

    boolean existsByPaymentOrderCode(Long paymentOrderCode);
}
