package com.example.SpringBoot_BE.dto.request.returnOrder;

import com.example.SpringBoot_BE.dto.request.returnItem.ReturnItemRequest;
import lombok.Data;

import java.util.List;

@Data
public class ReturnOrderRequest {
    private String orderCode;
    private String reason;
    private String note;
    private List<ReturnItemRequest> items;
}

