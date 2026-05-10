package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.CartItem;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CartItemRepository extends MongoRepository<CartItem, ObjectId> {
    List<CartItem> findByCartIdOrderByCreatedAtDesc(ObjectId cartId);

    void deleteByCartId(ObjectId cartId);
}
