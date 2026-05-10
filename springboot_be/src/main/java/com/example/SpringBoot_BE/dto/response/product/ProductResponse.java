package com.example.SpringBoot_BE.dto.response.product;

import com.example.SpringBoot_BE.dto.response.productImage.ProductImageResponse;
import com.example.SpringBoot_BE.dto.response.productVariant.ProductVariantResponse;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ProductResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private Double price;
    private String categoryId;
    private String categoryName;
    private Boolean isActive;
    private List<ProductVariantResponse> variants;
    private List<ProductImageResponse> images;
}

