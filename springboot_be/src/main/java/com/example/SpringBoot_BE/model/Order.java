package com.example.SpringBoot_BE.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "orders")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Order {
    @Id
    private ObjectId id;
    private String orderCode;
    private ObjectId userId;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private ObjectId couponId;
    private Double discountPercent;
    private Double discountValue;
    private Double subtotal;
    private Double finalTotal;        // USD
    private String status;            // PENDING, PAID, SHIPPED, DELIVERED, CANCELLED, RETURN
    private LocalDateTime deliveredAt;
    private String paymentMethod;
    private String checkoutSessionId;

    @CreatedDate
    private LocalDateTime createdAt;
    @LastModifiedDate
    private LocalDateTime updatedAt;
}
