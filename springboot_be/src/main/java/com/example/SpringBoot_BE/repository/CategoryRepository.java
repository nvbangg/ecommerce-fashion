package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Category;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends MongoRepository<Category, ObjectId> {
    Page<Category> findByDeletedAtIsNull(Pageable pageable);

    List<Category> findByParentId(ObjectId parentId);

    boolean existsBySlug(String uniqueSlug);

    Optional<Category> findBySlugAndDeletedAtIsNull(String slug);

    Optional<Category> findBySlug(String categorySlug);

    List<Category> findByParentIdIsNullAndDeletedAtIsNull();

    List<Category> findByParentIdAndDeletedAtIsNull(ObjectId parentId);
}
