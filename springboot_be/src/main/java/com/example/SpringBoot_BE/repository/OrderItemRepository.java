package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.OrderItem;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends MongoRepository<OrderItem, ObjectId> {
    List<OrderItem> findByOrderId(ObjectId orderId);
}
