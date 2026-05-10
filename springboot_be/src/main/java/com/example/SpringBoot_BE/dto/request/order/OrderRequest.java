package com.example.SpringBoot_BE.dto.request.order;

import com.example.SpringBoot_BE.dto.request.cartItem.CartItemRequest;
import lombok.Data;

import java.util.List;

@Data
public class OrderRequest {
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private String paymentMethod;
    private String couponId;
    private List<CartItemRequest> items;
    private String checkoutSessionId;
}

