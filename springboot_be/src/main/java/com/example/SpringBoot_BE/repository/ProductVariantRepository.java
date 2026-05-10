package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ProductVariant;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ProductVariantRepository extends MongoRepository<ProductVariant, ObjectId> {
    List<ProductVariant> findByProductIdAndDeletedAtIsNull(ObjectId productId);

    Collection<Object> findByProductId(ObjectId id);
}
