package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.cartItem.CartItemRequest;
import com.example.SpringBoot_BE.dto.response.cartItem.CartItemResponse;
import com.example.SpringBoot_BE.model.*;
import com.example.SpringBoot_BE.repository.*;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepo;
    private final ProductRepository productRepo;
    private final ProductVariantRepository variantRepo;
    private final ProductImageRepository imageRepo;
    private final CartItemRepository cartItemRepo;

    // =====================================================
    // 🧩 Lấy hoặc tạo mới giỏ hàng cho user
    // =====================================================
    public Cart getOrCreateCart(String userIdHex) {
        ObjectId userId = new ObjectId(userIdHex);
        return cartRepo.findByUserId(userId)
                .orElseGet(() -> cartRepo.save(Cart.builder().userId(userId).build()));
    }

    // =====================================================
    // 🧾 Lấy danh sách item trong giỏ
    // =====================================================
    public List<CartItemResponse> getCartItems(String userIdHex) {
        Cart cart = getOrCreateCart(userIdHex);
        List<CartItem> items = cartItemRepo.findByCartIdOrderByCreatedAtDesc(cart.getId());
        return items.stream().map(this::toResponse).toList();
    }

    // =====================================================
    // ➕ Thêm sản phẩm vào giỏ
    // =====================================================
    public List<CartItemResponse> addItem(String userIdHex, CartItemRequest req) {
        Cart cart = getOrCreateCart(userIdHex);
        ObjectId productId = new ObjectId(req.getProductId());
        ObjectId variantId = new ObjectId(req.getVariantId());

        List<CartItem> existing = cartItemRepo.findByCartIdOrderByCreatedAtDesc(cart.getId());
        Optional<CartItem> duplicate = existing.stream()
                .filter(ci -> ci.getVariantId().equals(variantId))
                .findFirst();

        if (duplicate.isPresent()) {
            CartItem ci = duplicate.get();
            ci.setQuantity(ci.getQuantity() + Math.max(1, req.getQuantity()));
            cartItemRepo.save(ci);
        } else {
            CartItem newItem = CartItem.builder()
                    .cartId(cart.getId())
                    .productId(productId)
                    .variantId(variantId)
                    .quantity(Math.max(1, req.getQuantity()))
                    .build();
            cartItemRepo.save(newItem);
        }

        return cartItemRepo.findByCartIdOrderByCreatedAtDesc(cart.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================================
    // ♻️ Cập nhật giỏ hàng (variant hoặc số lượng)
    // =====================================================
    public List<CartItemResponse> updateItem(String userIdHex, String cartItemIdHex, CartItemRequest req) {
        ObjectId userId = new ObjectId(userIdHex);
        ObjectId itemId = new ObjectId(cartItemIdHex);

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for userId=" + userIdHex));

        CartItem item = cartItemRepo.findById(itemId)
                .orElseThrow(() -> new RuntimeException("CartItem not found"));

        if (!item.getCartId().equals(cart.getId())) {
            throw new RuntimeException("Item not found in user's cart");
        }

        if (req.getVariantId() != null) {
            item.setVariantId(new ObjectId(req.getVariantId()));
        }
        if (req.getQuantity() != null && req.getQuantity() > 0) {
            item.setQuantity(req.getQuantity());
        }

        cartItemRepo.save(item);

        return cartItemRepo.findByCartIdOrderByCreatedAtDesc(cart.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================================
    // ❌ Xóa 1 item khỏi giỏ
    // =====================================================
    public void removeItem(String userIdHex, String cartItemIdHex) {
        ObjectId userId = new ObjectId(userIdHex);
        ObjectId itemId = new ObjectId(cartItemIdHex);

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for userId=" + userIdHex));

        cartItemRepo.findById(itemId)
                .ifPresentOrElse(
                        item -> {
                            if (!item.getCartId().equals(cart.getId())) {
                                throw new RuntimeException("Item not found in user's cart (cart mismatch)");
                            }
                            cartItemRepo.deleteById(itemId);
                        },
                        () -> {
                            throw new RuntimeException("Item not found in user's cart");
                        }
                );
    }

    // =====================================================
    // 🧹 Xóa toàn bộ giỏ hàng
    // =====================================================
    public void clear(String userIdHex) {
        Cart cart = getOrCreateCart(userIdHex);
        cartItemRepo.deleteByCartId(cart.getId());
    }

    // =====================================================
    // 🧱 Helper - mapping sang DTO
    // =====================================================
    private CartItemResponse toResponse(CartItem item) {
        String productName = null;
        String color = null;
        String size = null;
        Double price = null;
        String thumbnailUrl = null;

        if (item.getProductId() != null) {
            var productOpt = productRepo.findById(item.getProductId());
            if (productOpt.isPresent()) {
                var p = productOpt.get();
                productName = p.getName();
                price = p.getPrice();
            }

            thumbnailUrl = imageRepo
                    .findFirstByProductIdAndIsThumbnailTrueAndDeletedAtIsNull(item.getProductId())
                    .map(ProductImage::getUrl)
                    .orElse(null);
        }

        if (item.getVariantId() != null) {
            var variantOpt = variantRepo.findById(item.getVariantId());
            if (variantOpt.isPresent()) {
                var v = variantOpt.get();
                color = v.getColor();
                size = v.getSize();
            }
        }

        return CartItemResponse.builder()
                .id(item.getId().toHexString())
                .cartId(item.getCartId().toHexString())
                .productId(item.getProductId().toHexString())
                .variantId(item.getVariantId().toHexString())
                .quantity(item.getQuantity())
                .productName(productName)
                .color(color)
                .size(size)
                .price(price)
                .thumbnailUrl(thumbnailUrl)
                .build();
    }
}
