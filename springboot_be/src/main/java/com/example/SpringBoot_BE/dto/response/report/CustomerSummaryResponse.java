package com.example.SpringBoot_BE.dto.response.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerSummaryResponse {
    private long currentNewCustomers;
    private long previousNewCustomers;
    private long growthCount;
}
