package com.example.SpringBoot_BE.dto.response.returnItem;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnItemResponse {
    private String id;
    private String orderItemId;
    private int quantity;
    private double unitPrice;
    private String status;
    private LocalDateTime createdAt;
}
