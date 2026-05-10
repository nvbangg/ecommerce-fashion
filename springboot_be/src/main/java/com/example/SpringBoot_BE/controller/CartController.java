package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.cartItem.CartItemRequest;
import com.example.SpringBoot_BE.dto.response.cartItem.CartItemResponse;
import com.example.SpringBoot_BE.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USER')")
public class CartController {

    private final CartService cartService;

    // Helper: Get current user ID
    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        Object principal = auth.getPrincipal();
        return (principal instanceof String) ? (String) principal : null;
    }

    // 🛒 GET all cart items for current user
    @GetMapping
    public ResponseEntity<List<CartItemResponse>> getAllCartItems() {
        String userId = getCurrentUserId();
        List<CartItemResponse> items = cartService.getCartItems(userId);
        return ResponseEntity.ok(items);
    }

    // ➕ ADD item to cart
    @PostMapping
    public ResponseEntity<List<CartItemResponse>> addCartItem(@RequestBody CartItemRequest req) {
        String userId = getCurrentUserId();
        List<CartItemResponse> result = cartService.addItem(userId, req);
        return ResponseEntity.ok(result);
    }

    // ♻️ UPDATE cart item quantity or details
    @PutMapping("/{id}")
    public ResponseEntity<List<CartItemResponse>> updateCartItem(@PathVariable String id, @RequestBody CartItemRequest req) {
        String userId = getCurrentUserId();
        List<CartItemResponse> result = cartService.updateItem(userId, id, req);
        return ResponseEntity.ok(result);
    }

    // ❌ REMOVE item from cart
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeCartItem(@PathVariable String id) {
        String userId = getCurrentUserId();
        cartService.removeItem(userId, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart() {
        String userId = getCurrentUserId();
        cartService.clear(userId);
        return ResponseEntity.noContent().build();
    }
}
