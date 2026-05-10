package com.example.SpringBoot_BE.dto.request.productVariant;

import lombok.Data;

@Data
public class ProductVariantRequest {
    private String color;
    private String size;
    private Integer stock;
}

