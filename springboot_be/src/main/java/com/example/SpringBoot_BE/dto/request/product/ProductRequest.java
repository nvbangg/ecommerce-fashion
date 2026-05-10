package com.example.SpringBoot_BE.dto.request.product;

import lombok.Data;

@Data
public class ProductRequest {
    private String name;
    private String description;
    private Double price;
    private String categoryId;
    private Boolean isActive = true;
}

