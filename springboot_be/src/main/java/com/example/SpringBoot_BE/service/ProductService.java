package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.product.ProductRequest;
import com.example.SpringBoot_BE.dto.request.productVariant.ProductVariantRequest;
import com.example.SpringBoot_BE.dto.response.product.ProductResponse;
import com.example.SpringBoot_BE.dto.response.product.ProductStatsResponse;
import com.example.SpringBoot_BE.dto.response.productImage.ProductImageResponse;
import com.example.SpringBoot_BE.dto.response.productVariant.ProductVariantResponse;
import com.example.SpringBoot_BE.model.*;
import com.example.SpringBoot_BE.repository.*;
import com.example.SpringBoot_BE.util.SlugGenerator;
import com.example.SpringBoot_BE.util.UploadImage;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepo;
    private final ProductVariantRepository variantRepo;
    private final ProductImageRepository imageRepo;
    private final CategoryRepository categoryRepo;
    private final UploadImage uploadImage;
    private final MongoTemplate mongoTemplate;
    private final SlugGenerator slugGenerator;

    // =====================================================
    // 🔤 SLUG duy nhất
    // =====================================================
    private String generateUniqueSlug(String name) {
        String base = slugGenerator.toSlug(name);
        String slug = base;
        int count = 1;
        while (productRepo.existsBySlug(slug)) {
            slug = base + "-" + count++;
        }
        return slug;
    }

    // =====================================================
    // 📊 Thống kê theo danh mục
    // =====================================================
    public List<ProductStatsResponse> getStatsByCategory() {
        List<Category> parents = categoryRepo.findByParentIdIsNullAndDeletedAtIsNull();

        return parents.stream().map(this::toStatsResponse).toList();
    }

    private ProductStatsResponse toStatsResponse(Category parent) {
        List<ObjectId> allIds = collectCategoryIdsRecursive(parent.getId());
        long count = productRepo.countByCategoryIdInAndDeletedAtIsNull(allIds);

        return ProductStatsResponse.builder().categoryId(parent.getId().toHexString()).categoryName(parent.getName()).count(count).build();
    }

    private List<ObjectId> collectCategoryIdsRecursive(ObjectId parentId) {
        List<ObjectId> ids = new ArrayList<>();
        ids.add(parentId);
        List<Category> children = categoryRepo.findByParentIdAndDeletedAtIsNull(parentId);
        for (Category c : children) {
            ids.addAll(collectCategoryIdsRecursive(c.getId()));
        }
        return ids;
    }

    // =====================================================
    // 🔍 GET tất cả sản phẩm (lọc, phân trang)
    // =====================================================
    public Page<ProductResponse> getAllProducts(String keyword, String categorySlug, String color, List<String> sizes, Boolean inStock, Boolean active, String sortOption, Pageable pageable) {
        Query q = new Query();

        q.addCriteria(Criteria.where("deletedAt").is(null));

        if (keyword != null && !keyword.isBlank()) {
            q.addCriteria(Criteria.where("name").regex(keyword, "i"));
        }

        if (categorySlug != null && !categorySlug.isBlank()) {
            categoryRepo.findBySlug(categorySlug).ifPresent(cat -> {
                List<ObjectId> allIds = collectCategoryIdsRecursive(cat.getId());
                q.addCriteria(Criteria.where("categoryId").in(allIds));
            });
        }

        if (active != null) {
            q.addCriteria(Criteria.where("isActive").is(active));
        }

        // lọc theo variant
        boolean hasColor = color != null;
        boolean hasSize = sizes != null && !sizes.isEmpty();
        boolean checkStock = Boolean.TRUE.equals(inStock);

        if (hasColor || hasSize || checkStock) {
            Query variantQuery = new Query();
            if (hasColor) variantQuery.addCriteria(Criteria.where("color").is(color));
            if (hasSize) variantQuery.addCriteria(Criteria.where("size").in(sizes));
            if (checkStock) variantQuery.addCriteria(Criteria.where("stock").gt(0));

            List<ProductVariant> variants = mongoTemplate.find(variantQuery, ProductVariant.class);
            Set<ObjectId> productIds = variants.stream().map(ProductVariant::getProductId).collect(Collectors.toSet());
            if (productIds.isEmpty()) return Page.empty(pageable);
            q.addCriteria(Criteria.where("_id").in(productIds));
        }

        long total = mongoTemplate.count(q, Product.class);

        Sort sort = switch (sortOption != null ? sortOption.toLowerCase() : "newest") {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };

        q.with(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));

        List<Product> products = mongoTemplate.find(q, Product.class);
        return new PageImpl<>(products.stream().map(this::toResponse).toList(), pageable, total);
    }

    // =====================================================
    // 🧾 GET chi tiết sản phẩm
    // =====================================================
    public ProductResponse getBySlug(String slug) {
        Product p = productRepo.findBySlugAndDeletedAtIsNull(slug).orElseThrow(() -> new RuntimeException("Product not found"));
        return toResponse(p);
    }

    // =====================================================
    // 🧾 GET chi tiết sản phẩm theo ID
    // =====================================================
    public ProductResponse getById(String idHex) {
        ObjectId id = new ObjectId(idHex);
        Product p = productRepo.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
        return toResponse(p);
    }


    // =====================================================
    // ➕ Tạo sản phẩm (JSON payload)
    // =====================================================
    public ProductResponse create(ProductRequest req) {
        Product p = new Product();
        BeanUtils.copyProperties(req, p);

        if (req.getCategoryId() != null && !req.getCategoryId().isEmpty()) {
            p.setCategoryId(new ObjectId(req.getCategoryId()));
        }

        p.setSlug(generateUniqueSlug(req.getName()));
        p.setIsActive(true);

        productRepo.save(p);
        return toResponse(p);
    }


    // =====================================================
    // ✏️ Cập nhật sản phẩm (JSON payload)
    // =====================================================
    public ProductResponse update(String idHex, ProductRequest req) {
        Product p = productRepo.findById(new ObjectId(idHex))
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (!Objects.equals(p.getName(), req.getName())) {
            p.setSlug(generateUniqueSlug(req.getName()));
        }

        p.setName(req.getName());
        p.setDescription(req.getDescription());
        p.setPrice(req.getPrice());
        p.setIsActive(req.getIsActive());

        if (req.getCategoryId() != null) {
            try {
                ObjectId cateId = new ObjectId(req.getCategoryId());
                p.setCategoryId(cateId);
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid categoryId — not a hex ObjectId");
            }
        }

        productRepo.save(p);
        return toResponse(p);
    }

    // =====================================================
    // 🟢 PATCH active (chuẩn hóa theo HTTP semantics)
    // =====================================================
    public ProductResponse patchActiveStatus(String idHex, Boolean active) {
        ObjectId id = new ObjectId(idHex);
        Product p = productRepo.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));

        p.setIsActive(active);
        p.setUpdatedAt(LocalDateTime.now());

        productRepo.save(p);
        return toResponse(p);
    }

    // =====================================================
    // 🖼️ Upload ảnh: xoá toàn bộ cũ trên Cloudinary + DB rồi upload mới
    // =====================================================
    public List<ProductImageResponse> uploadImages(
            String idHex,
            String color,
            List<MultipartFile> files
    ) throws IOException {
        ObjectId productId = new ObjectId(idHex);
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        // 🔎 Lấy danh sách ảnh hiện có của product theo color (nếu có)
        List<ProductImage> oldImages;

        if (color != null && !color.isBlank()) {
            oldImages = imageRepo.findByProductIdAndColor(productId, color.toLowerCase());
        } else {
            oldImages = imageRepo.findByProductIdAndColorIsNull(productId);
        }

        // 🗑 Xoá hết ảnh cũ trước (cloud + DB)
        for (ProductImage img : oldImages) {
            try {
                uploadImage.deleteImage(img.getUrl());
            } catch (Exception ignored) {
            }
        }
        if (!oldImages.isEmpty()) {
            imageRepo.deleteAll(oldImages);
        }

        // ❌ Không có file mới -> chỉ xoá, không thêm
        if (files == null || files.isEmpty()) {
            return Collections.emptyList();
        }

        // 🆕 Có file mới -> upload và lưu lại
        List<ProductImage> newImages = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            String url = uploadImage.uploadImage(files.get(i));

            newImages.add(ProductImage.builder()
                    .productId(productId)
                    .color((color != null && !color.isBlank()) ? color.toLowerCase() : null)
                    .url(url)
                    // thumbnail cho product chung (không color) nếu muốn
                    .isThumbnail(color == null && i == 0)
                    .build());
        }

        imageRepo.saveAll(newImages);
        return newImages.stream().map(this::toImageResponse).toList();
    }


    // =====================================================
    // 🗑️ Soft delete giữ nguyên
    // =====================================================
    public void softDelete(String idHex) {
        ObjectId id = new ObjectId(idHex);
        Product p = productRepo.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
        p.setIsActive(false);
        p.setDeletedAt(LocalDateTime.now());
        productRepo.save(p);

        variantRepo.findByProductIdAndDeletedAtIsNull(p.getId()).forEach(v -> {
            v.setDeletedAt(LocalDateTime.now());
            variantRepo.save(v);
        });

        imageRepo.findByProductIdAndDeletedAtIsNull(p.getId()).forEach(i -> {
            i.setDeletedAt(LocalDateTime.now());
            imageRepo.save(i);
        });
    }

    // =====================================================
    // 🎨 Variant CRUD (payload JSON)
    // =====================================================
    public ProductVariantResponse addVariant(String productIdHex, ProductVariantRequest req) {
        ProductVariant v = ProductVariant.builder().productId(new ObjectId(productIdHex)).color(req.getColor()).size(req.getSize()).stock(req.getStock()).build();
        variantRepo.save(v);
        return toVariantResponse(v);
    }

    public ProductVariantResponse updateVariant(String variantIdHex, ProductVariantRequest req) {
        ObjectId id = new ObjectId(variantIdHex);
        ProductVariant v = variantRepo.findById(id).orElseThrow(() -> new RuntimeException("Variant not found"));
        if (req.getColor() != null) v.setColor(req.getColor());
        if (req.getSize() != null) v.setSize(req.getSize());
        if (req.getStock() != null) v.setStock(req.getStock());
        variantRepo.save(v);
        return toVariantResponse(v);
    }

    public void deleteVariant(String variantIdHex) {
        ObjectId id = new ObjectId(variantIdHex);
        ProductVariant v = variantRepo.findById(id).orElseThrow(() -> new RuntimeException("Variant not found"));
        v.setDeletedAt(LocalDateTime.now());
        variantRepo.save(v);
    }

    public List<ProductResponse> searchForChatBot(String keyword,
                                                  String gender,
                                                  String categorySlug,
                                                  String color,
                                                  List<String> sizes,
                                                  int limit) {
        Query query = new Query();

        // Luôn chỉ lấy sản phẩm active và chưa xóa
        query.addCriteria(Criteria.where("isActive").is(true));
        query.addCriteria(Criteria.where("deletedAt").exists(false));

        if (keyword != null && !keyword.isBlank()) {
            query.addCriteria(Criteria.where("name").regex(keyword, "i"));
        }

        if (categorySlug != null && !categorySlug.isBlank()) {
            categoryRepo.findBySlug(categorySlug).ifPresent(cat -> {
                List<ObjectId> allIds = collectCategoryIdsRecursive(cat.getId());
                query.addCriteria(Criteria.where("categoryId").in(allIds));
            });
        }

        // Lọc theo variant (color + size + còn hàng)
        if ((color != null && !color.isBlank()) || (sizes != null && !sizes.isEmpty())) {
            Query vQuery = new Query();
            vQuery.addCriteria(Criteria.where("stock").gt(0));
            if (color != null && !color.isBlank()) {
                vQuery.addCriteria(Criteria.where("color").regex("^" + color + "$", "i"));
            }
            if (sizes != null && !sizes.isEmpty()) {
                List<String> cleanedSizes = sizes.stream()
                        .map(String::trim)
                        .toList();
                vQuery.addCriteria(Criteria.where("size").in(cleanedSizes));
            }

            List<ProductVariant> variants = mongoTemplate.find(vQuery, ProductVariant.class);
            Set<ObjectId> productIds = variants.stream()
                    .map(ProductVariant::getProductId)
                    .collect(Collectors.toSet());

            if (productIds.isEmpty()) {
                return Collections.emptyList();
            }
            query.addCriteria(Criteria.where("_id").in(productIds));
        }

        query.limit(limit);
        query.with(Sort.by(Sort.Direction.DESC, "createdAt"));

        List<Product> products = mongoTemplate.find(query, Product.class);
        return products.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // =====================================================
    // 🧱 Helper mapping
    // =====================================================
    private ProductResponse toResponse(Product p) {
        String categoryName = null;
        if (p.getCategoryId() != null) {
            categoryName = categoryRepo.findById(p.getCategoryId()).map(Category::getName).orElse(null);
        }

        List<ProductVariantResponse> variants = variantRepo.findByProductIdAndDeletedAtIsNull(p.getId()).stream().map(this::toVariantResponse).toList();

        List<ProductImageResponse> images = imageRepo.findByProductIdAndDeletedAtIsNull(p.getId()).stream().map(this::toImageResponse).toList();

        return ProductResponse.builder().id(p.getId().toHexString()).name(p.getName()).slug(p.getSlug()).description(p.getDescription()).price(p.getPrice()).categoryId(p.getCategoryId() != null ? p.getCategoryId().toHexString() : null).categoryName(categoryName).isActive(p.getIsActive()).variants(variants).images(images).build();
    }

    private ProductVariantResponse toVariantResponse(ProductVariant v) {
        return ProductVariantResponse.builder().id(v.getId().toHexString()).color(v.getColor()).size(v.getSize()).stock(v.getStock()).build();
    }

    private ProductImageResponse toImageResponse(ProductImage i) {
        return ProductImageResponse.builder().id(i.getId().toHexString()).productId(i.getProductId().toHexString()).color(i.getColor()).url(i.getUrl()).isThumbnail(i.getIsThumbnail()).build();
    }
}
