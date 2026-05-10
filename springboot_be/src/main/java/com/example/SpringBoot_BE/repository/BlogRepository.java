package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Blog;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BlogRepository extends MongoRepository<Blog, ObjectId> {
    Page<Blog> findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(String title, Pageable pageable);

    Page<Blog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    boolean existsBySlug(String slug);

    Optional<Blog> findBySlug(String slug);
}
