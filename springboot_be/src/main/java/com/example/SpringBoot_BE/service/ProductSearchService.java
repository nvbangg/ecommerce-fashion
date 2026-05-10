package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.response.product.ProductResponse;
import com.example.SpringBoot_BE.model.Category;
import com.example.SpringBoot_BE.model.Product;
import com.example.SpringBoot_BE.model.ProductImage;
import com.example.SpringBoot_BE.model.ProductVariant;
import com.example.SpringBoot_BE.repository.CategoryRepository;
import com.example.SpringBoot_BE.repository.ProductImageRepository;
import com.example.SpringBoot_BE.repository.ProductVariantRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductSearchService {

    private final ObjectMapper mapper = new ObjectMapper();

    private final ProductService productService;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;

    private Category getCategoryById(ObjectId id) {
        if (id == null) return null;
        return categoryRepository.findById(id).orElse(null);
    }

    private List<ProductVariant> getVariantsByProductId(ObjectId productId) {
        return variantRepository.findByProductIdAndDeletedAtIsNull(productId);
    }

    private List<ProductImage> getImagesByProductId(ObjectId productId) {
        return imageRepository.findByProductIdAndDeletedAtIsNull(productId);
    }

    public List<Map<String, Object>> searchRelevantProducts(String keyword, int height, int weight, String categorySlug) {
        if (keyword == null || keyword.isBlank()) {
            return Collections.emptyList();
        }

        String suggestedSize = suggestSize(height, weight);
        List<String> sizes = suggestedSize != null ? List.of(suggestedSize) : null;

        List<ProductResponse> results;

        // Ưu tiên 1: Tìm có size + category
        results = productService.searchForChatBot(keyword.trim(), null, categorySlug, null, sizes, 10);

        // Ưu tiên 2: Bỏ size, giữ category
        if (results.isEmpty()) {
            results = productService.searchForChatBot(keyword.trim(), null, categorySlug, null, null, 15);
        }

        // Ưu tiên 3: Tìm rộng ra toàn bộ (vẫn giữ category nếu có)
        if (results.isEmpty()) {
            results = productService.searchForChatBot(keyword.trim(), null, null, null, null, 20);
        }

        return results.stream()
                .limit(5)
                .map(resp -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", resp.getId());
                    map.put("name", resp.getName());
                    map.put("slug", resp.getSlug());
                    map.put("price", resp.getPrice());
                    map.put("categoryName", resp.getCategoryName() != null ? resp.getCategoryName() : "");
                    map.put("variants", resp.getVariants() != null ? resp.getVariants() : Collections.emptyList());
                    map.put("images", resp.getImages() != null ? resp.getImages() : Collections.emptyList());
                    return map;
                })
                .collect(Collectors.toList());
    }

    // THÊM METHOD MỚI ĐỂ CHUYỂN PRODUCT → MAP
    private Map<String, Object> convertProductToMap(Product p,
                                                    Category category,
                                                    List<ProductVariant> variants,
                                                    List<ProductImage> images) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", p.getId().toHexString());
        map.put("name", p.getName());
        map.put("slug", p.getSlug());
        map.put("price", p.getPrice());
        map.put("categoryName", category != null ? category.getName() : "");
        map.put("variants", variants != null ? variants : Collections.emptyList());
        map.put("images", images != null ? images : Collections.emptyList());
        return map;
    }

    private List<Map<String, Object>> convertToList(JsonNode arr) {
        return StreamSupport.stream(arr.spliterator(), false)
                .map(node -> mapper.convertValue(node, new TypeReference<Map<String, Object>>() {}))
                .collect(Collectors.toList());
    }

    private String suggestSize(int height, int weight) {
        double bmi = weight / Math.pow(height / 100.0, 2);
        if (bmi >= 27.5) return "2XL";
        if (bmi >= 25) return "XL";
        if (bmi >= 23) return "L";
        return "M";
    }
}