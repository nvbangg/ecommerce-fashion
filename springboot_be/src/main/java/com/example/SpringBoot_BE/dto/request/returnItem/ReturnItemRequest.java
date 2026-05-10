package com.example.SpringBoot_BE.dto.request.returnItem;

import lombok.Data;

@Data
public class ReturnItemRequest {
    private String orderItemId;
    private Integer quantity;
    private Double unitPrice;
}

