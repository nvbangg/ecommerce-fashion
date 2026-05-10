package com.example.SpringBoot_BE.dto.request.cartItem;

import lombok.Data;

@Data
public class CartItemRequest {
    private String productId;
    private String variantId;
    private Integer quantity;
}
