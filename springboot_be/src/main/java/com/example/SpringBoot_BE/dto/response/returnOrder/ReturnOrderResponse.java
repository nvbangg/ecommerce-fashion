package com.example.SpringBoot_BE.dto.response.returnOrder;

import com.example.SpringBoot_BE.dto.response.returnItem.ReturnItemResponse;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ReturnOrderResponse {
    private String id;
    private String returnCode;
    private String orderId;
    private String orderCode;
    private String userId;
    private String reason;
    private String note;
    private String status;
    private Double refundAmount;
    private List<ReturnItemResponse> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
