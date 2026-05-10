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
import java.util.List;

@Document(collection = "return_orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnOrder {
    @Id
    private ObjectId id;
    private String returnCode;
    private ObjectId orderId;
    private ObjectId userId;
    private String reason;
    private String note;
    private String status; // REQUESTED, APPROVED, REJECTED, RECEIVED, COMPLETED
    private Double refundAmount;
    @CreatedDate
    private LocalDateTime createdAt;
    @LastModifiedDate
    private LocalDateTime updatedAt;
}
