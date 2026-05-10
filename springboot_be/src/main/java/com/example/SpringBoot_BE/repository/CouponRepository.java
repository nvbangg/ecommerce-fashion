package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Coupon;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CouponRepository extends MongoRepository<Coupon, ObjectId> {
    Optional<Coupon> findByCode(String code);

    Page<Coupon> findByDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);

    Page<Coupon> findByCodeContainingIgnoreCaseAndDeletedAtIsNullOrderByCreatedAtDesc(String keyword, Pageable pageable);
}
