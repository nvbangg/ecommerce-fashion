package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.product.ProductRequest;
import com.example.SpringBoot_BE.dto.request.productVariant.ProductVariantRequest;
import com.example.SpringBoot_BE.dto.response.product.ProductResponse;
import com.example.SpringBoot_BE.dto.response.product.ProductStatsResponse;
import com.example.SpringBoot_BE.dto.response.productImage.ProductImageResponse;
import com.example.SpringBoot_BE.dto.response.productVariant.ProductVariantResponse;
import com.example.SpringBoot_BE.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // 🧾 GET statistics by category (ADMIN/EMPLOYEE only)
    @GetMapping("/stats")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<List<ProductStatsResponse>> getStatsByCategory() {
        return ResponseEntity.ok(productService.getStatsByCategory());
    }

    // 🛍️ GET all products (public)
    @GetMapping
    public ResponseEntity<Page<ProductResponse>> getAllProducts(@RequestParam(required = false) String keyword, @RequestParam(required = false) String categorySlug, @RequestParam(required = false) String color, @RequestParam(required = false) List<String> sizes, @RequestParam(required = false) Boolean inStock, @RequestParam(required = false) Boolean active, @RequestParam(required = false, defaultValue = "newest") String sort, Pageable pageable) {
        Page<ProductResponse> page = productService.getAllProducts(keyword, categorySlug, color, sizes, inStock, active, sort, pageable);
        return ResponseEntity.ok(page);
    }

    // 🔍 GET product by slug (public)
    @GetMapping("/detail/{slug}")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getBySlug(slug));
    }

    // 🔎 GET product by internal ID (ADMIN/EMPLOYEE only)
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable String id) {
        return ResponseEntity.ok(productService.getById(id));
    }

    @GetMapping("/search-for-chat")
    public ResponseEntity<List<ProductResponse>> searchProductsForChat(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String categorySlug,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) List<String> sizes,
            @RequestParam(defaultValue = "5") int limit) {

        List<ProductResponse> results = productService.searchForChatBot(
                keyword, gender, categorySlug, color, sizes, limit);
        return ResponseEntity.ok(results);
    }

    // ➕ CREATE new product (ADMIN/EMPLOYEE only)
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<ProductResponse> createProduct(@RequestBody ProductRequest req) {
        ProductResponse createdProduct = productService.create(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdProduct);
    }

    // ♻️ UPDATE product (ADMIN/EMPLOYEE only)
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable String id, @RequestBody ProductRequest req) {
        return ResponseEntity.ok(productService.update(id, req));
    }

    // ✅ TOGGLE product active status (ADMIN only)
    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ProductResponse> patchActiveStatus(@PathVariable String id, @RequestBody Map<String, Boolean> body) {
        Boolean isActive = body.get("isActive");
        return ResponseEntity.ok(productService.patchActiveStatus(id, isActive));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        productService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    // 📦 UPLOAD product images (ADMIN/EMPLOYEE only)
    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<List<ProductImageResponse>> uploadImages(@PathVariable String id, @RequestParam(required = false) String color, @RequestPart(value = "files", required = false) List<MultipartFile> files) throws IOException {
        return ResponseEntity.ok(productService.uploadImages(id, color, files));
    }

    // 🎨 ADD a new product variant (ADMIN/EMPLOYEE only)
    @PostMapping("/{id}/variants")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<ProductVariantResponse> addVariant(@PathVariable String id, @RequestBody ProductVariantRequest req) {
        ProductVariantResponse variant = productService.addVariant(id, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(variant);
    }

    // 📝 UPDATE a product variant (ADMIN/EMPLOYEE only)
    @PutMapping("/variants/{variantId}")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<ProductVariantResponse> updateVariant(@PathVariable String variantId, @RequestBody ProductVariantRequest req) {
        return ResponseEntity.ok(productService.updateVariant(variantId, req));
    }

    // 🗑️ DELETE a product variant (ADMIN only)
    @DeleteMapping("/variants/{variantId}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> deleteVariant(@PathVariable String variantId) {
        productService.deleteVariant(variantId);
        return ResponseEntity.noContent().build();
    }
}
