package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.category.CategoryRequest;
import com.example.SpringBoot_BE.dto.response.category.CategoryResponse;
import com.example.SpringBoot_BE.model.Category;
import com.example.SpringBoot_BE.repository.CategoryRepository;
import com.example.SpringBoot_BE.util.SlugGenerator;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final MongoTemplate mongoTemplate;
    private final CategoryRepository categoryRepo;
    private final SlugGenerator slugGenerator;

    // =====================================================
    // 🧱 Convert Entity → DTO
    // =====================================================
    private CategoryResponse toResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId().toHexString())
                .name(category.getName())
                .slug(category.getSlug())
                .parentId(category.getParentId() != null ? category.getParentId().toHexString() : null)
                .parentSlug(category.getParentSlug())
                .build();
    }

    // =====================================================
    // 🔗 Sinh slug duy nhất
    // =====================================================
    private String generateUniqueSlug(String input) {
        String baseSlug = slugGenerator.toSlug(input);
        String slug = baseSlug;
        int count = 1;
        while (categoryRepo.existsBySlug(slug)) {
            slug = baseSlug + "-" + count++;
        }
        return slug;
    }

    // =====================================================
    // ➕ Tạo category
    // =====================================================
    public CategoryResponse createCategory(CategoryRequest req) {
        String slug = generateUniqueSlug(req.getName());
        String parentSlug = null;
        ObjectId parentId = null;

        if (StringUtils.hasText(req.getParentId())) {
            parentId = new ObjectId(req.getParentId());
            categoryRepo.findById(parentId).ifPresent(parent -> {
                if (parent.getSlug() != null) req.setParentSlug(parent.getSlug());
            });
            parentSlug = req.getParentSlug();
        }

        Category category = Category.builder()
                .name(req.getName())
                .slug(slug)
                .parentId(parentId)
                .parentSlug(parentSlug)
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(categoryRepo.save(category));
    }

    // =====================================================
    // ✏️ Cập nhật category
    // =====================================================
    public Optional<CategoryResponse> updateCategory(String idHex, CategoryRequest req) {
        ObjectId id = new ObjectId(idHex);

        return categoryRepo.findById(id).map(category -> {
            boolean nameChanged = false;

            if (StringUtils.hasText(req.getName()) && !req.getName().equalsIgnoreCase(category.getName())) {
                category.setName(req.getName());
                nameChanged = true;
            }

            if (nameChanged) {
                category.setSlug(generateUniqueSlug(req.getName()));
            }

            if (req.getParentId() != null) {
                ObjectId parentId = new ObjectId(req.getParentId());
                category.setParentId(parentId);

                String newParentSlug = categoryRepo.findById(parentId)
                        .map(Category::getSlug)
                        .orElse(null);

                category.setParentSlug(newParentSlug);
            }

            return toResponse(categoryRepo.save(category));
        });
    }

    // =====================================================
    // 📃 Lấy tất cả category
    // =====================================================
    public Page<CategoryResponse> getAllCategories(Pageable pageable) {
        return categoryRepo.findByDeletedAtIsNull(pageable)
                .map(this::toResponse);
    }

    // =====================================================
    // 🗑️ Xóa mềm (cả con)
    // =====================================================
    public boolean softDeleteCategory(String idHex) {
        ObjectId id = new ObjectId(idHex);
        List<ObjectId> ids = new ArrayList<>();
        collectIdsRecursive(id, ids);

        if (ids.isEmpty()) return false;

        Query query = new Query(Criteria.where("_id").in(ids));
        Update update = new Update().set("deletedAt", LocalDateTime.now());
        mongoTemplate.updateMulti(query, update, Category.class);

        return true;
    }

    private void collectIdsRecursive(ObjectId parentId, List<ObjectId> ids) {
        ids.add(parentId);
        List<Category> children = categoryRepo.findByParentId(parentId);
        for (Category child : children) {
            collectIdsRecursive(child.getId(), ids);
        }
    }

    // =====================================================
    // 🔍 Lấy theo slug
    // =====================================================
    public CategoryResponse getBySlug(String slug) {
        Category category = categoryRepo.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new RuntimeException("Category not found"));
        return toResponse(category);
    }
}
