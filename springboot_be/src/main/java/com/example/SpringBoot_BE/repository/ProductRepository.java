package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Product;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;


@Repository
public interface ProductRepository extends MongoRepository<Product, ObjectId> {
    long countByCategoryIdInAndDeletedAtIsNull(List<ObjectId> categoryIds);

    boolean existsBySlug(String slug);

    Optional<Product> findBySlugAndDeletedAtIsNull(String slug);
}

