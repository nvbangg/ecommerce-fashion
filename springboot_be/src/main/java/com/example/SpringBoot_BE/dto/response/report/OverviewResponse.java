package com.example.SpringBoot_BE.dto.response.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverviewResponse {
    private double totalRevenue;
    private long totalEmployees;
    private long totalCustomers;
    private long totalCategories;
    private long totalProducts;
    private long totalOrders;
}
