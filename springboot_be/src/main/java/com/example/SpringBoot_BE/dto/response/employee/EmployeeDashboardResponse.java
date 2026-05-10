package com.example.SpringBoot_BE.dto.response.employee;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeDashboardResponse {
    private String id;
    private String fullName;
    private String email;
    private Double hourlyRate;
    private Double totalHours;
    private Double totalSalary;
    private Integer month;
    private Integer year;
}
