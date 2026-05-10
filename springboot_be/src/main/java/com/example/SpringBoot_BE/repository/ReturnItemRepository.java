package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ReturnItem;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReturnItemRepository extends MongoRepository<ReturnItem, ObjectId> {
    List<ReturnItem> findByReturnOrderId(ObjectId id);
}
