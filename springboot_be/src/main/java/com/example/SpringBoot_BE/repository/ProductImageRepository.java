package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.ProductImage;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductImageRepository extends MongoRepository<ProductImage, ObjectId> {
    List<ProductImage> findByProductIdAndDeletedAtIsNull(ObjectId productId);

    Optional<ProductImage> findFirstByProductIdAndIsThumbnailTrueAndDeletedAtIsNull(ObjectId id);

    List<ProductImage> findByProductIdAndColor(ObjectId productId, String color);

    List<ProductImage> findByProductIdAndColorIsNull(ObjectId productId);
}
