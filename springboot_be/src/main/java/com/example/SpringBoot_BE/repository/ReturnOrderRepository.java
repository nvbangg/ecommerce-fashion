package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ReturnOrder;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReturnOrderRepository extends MongoRepository<ReturnOrder, ObjectId> {
    Page<ReturnOrder> findByUserIdOrderByCreatedAtDesc(ObjectId userId, Pageable pageable);

    Optional<ReturnOrder> findByReturnCode(String returnCode);
}
