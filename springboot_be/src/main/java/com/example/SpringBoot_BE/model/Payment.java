package com.example.SpringBoot_BE.model;

import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "payments")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Payment {
    @Id
    private ObjectId id;

    private ObjectId orderId;
    private Long paymentOrderCode;
    private String paymentLink;
    private String qrCodeUrl;
    private String paymentStatus;                // PAID, FAILED, REFUNDED
    private LocalDateTime paidAt;
    private Double amountVND;                    // số tiền thực tế thanh toán (VND)
    private String transactionId;
    private String description;
    private String failureReason;                // nếu FAILED

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
